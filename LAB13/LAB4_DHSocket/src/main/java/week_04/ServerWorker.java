package week_04;

import java.io.EOFException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.function.Consumer;

/**
 * Luồng nền chạy Socket Server cho form frm_socket_Server (giúp giao diện Swing không bị đơ khi chờ kết nối).
 */
public final class ServerWorker {

    private final int port;
    private final Consumer<String> logger;
    private volatile boolean running;
    private ServerSocket serverSocket;

    public ServerWorker(int port, Consumer<String> logger) {
        this.port = port;
        this.logger = logger;
    }

    public void start() throws Exception {
        serverSocket = new ServerSocket(port);
        running = true;
        Thread t = new Thread(this::acceptLoop, "dh-socket-server");
        t.setDaemon(true);
        t.start();
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (Exception ex) {
        }
    }

    private void acceptLoop() {
        logger.accept("Server đang nghe cổng TCP " + port + " ...");
        while (running) {
            try {
                Socket client = serverSocket.accept();
                Thread handler = new Thread(() -> handleClient(client), "dh-client-handler");
                handler.setDaemon(true);
                handler.start();
            } catch (Exception ex) {
                if (running) {
                    logger.accept("Lỗi accept: " + ex.getMessage());
                }
            }
        }
    }

    private void handleClient(Socket socket) {
        String remote = String.valueOf(socket.getRemoteSocketAddress());
        try (Socket s = socket; SocketProtocol.Channel ch = SocketProtocol.server(s)) {
            logger.accept("Client kết nối: " + remote + " | vân tay khóa AES = " + ch.keyFingerprint());
            HistoryDao.tryInsert("Server", "HANDSHAKE " + remote, "SUCCESS");
            while (running) {
                String plain = ch.receive();
                logger.accept("  [Ciphertext] " + ch.lastCiphertext);
                logger.accept("  [Plaintext ] " + plain);
                HistoryDao.tryInsert("Server", "RECEIVE", "SUCCESS");
            }
        } catch (EOFException ex) {
            logger.accept("Client ngắt kết nối: " + remote);
        } catch (Exception ex) {
            if (running) {
                logger.accept("Lỗi client " + remote + ": " + ex.getMessage());
                HistoryDao.tryInsert("Server", "ERROR", "FAIL");
            }
        }
    }
}