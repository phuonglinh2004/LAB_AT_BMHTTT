package week_04;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.PublicKey;

/**
 * Giao thức đơn giản cho Bài 4.2:
 *   1. Bắt tay Diffie-Hellman (DH):
 *      - Server tạo cặp khóa DH, gửi public key cho Client.
 *      - Client nhận public key Server, tạo cặp khóa DH cùng tham số (p, g), gửi public key của mình cho Server.
 *      - Hai bên tự tính bí mật chung và dẫn xuất khóa AES-128 giống hệt nhau.
 *   2. Truyền thông điệp:
 *      - Bên gửi mã hóa AES-128-GCM rồi gửi khung [độ dài 4 byte][chuỗi Base64].
 *      - Bên nhận giải mã AES-128-GCM để thu lại bản rõ UTF-8.
 */
public final class SocketProtocol {

    public static final int DEFAULT_PORT = 12345;
    private static final int MAX_FRAME = 1024 * 1024; // giới hạn khung 1 MB để tránh cấp phát quá lớn

    private SocketProtocol() {
    }

    public static final class Channel implements AutoCloseable {

        private final Socket socket;
        private final DataInputStream in;
        private final DataOutputStream out;
        private final byte[] aesKey;
        public String lastCiphertext;

        private Channel(Socket socket, DataInputStream in, DataOutputStream out, byte[] aesKey) {
            this.socket = socket;
            this.in = in;
            this.out = out;
            this.aesKey = aesKey;
        }

        public String keyFingerprint() throws Exception {
            return CryptoUtil.fingerprint(aesKey);
        }

        public synchronized String send(String plaintext) throws Exception {
            String cipher = CryptoUtil.encryptAesGcm(plaintext, aesKey);
            writeFrame(out, cipher.getBytes(StandardCharsets.UTF_8));
            lastCiphertext = cipher;
            return cipher;
        }

        public String receive() throws Exception {
            byte[] frame = readFrame(in);
            String cipher = new String(frame, StandardCharsets.UTF_8);
            lastCiphertext = cipher;
            return CryptoUtil.decryptAesGcm(cipher, aesKey);
        }

        @Override
        public void close() throws Exception {
            socket.close();
        }
    }

    public static Channel server(Socket socket) throws Exception {
        DataInputStream in = new DataInputStream(socket.getInputStream());
        DataOutputStream out = new DataOutputStream(socket.getOutputStream());

        KeyPair myKeys = CryptoUtil.generateDhKeyPair();
        byte[] myPub = myKeys.getPublic().getEncoded();
        writeFrame(out, myPub);

        byte[] peerPubBytes = readFrame(in);
        PublicKey peerPub = CryptoUtil.decodeDhPublicKey(peerPubBytes);
        byte[] secret = CryptoUtil.sharedSecret(myKeys.getPrivate(), peerPub);
        byte[] aesKey = CryptoUtil.deriveAesKey(secret);
        return new Channel(socket, in, out, aesKey);
    }

    public static Channel client(Socket socket) throws Exception {
        DataInputStream in = new DataInputStream(socket.getInputStream());
        DataOutputStream out = new DataOutputStream(socket.getOutputStream());

        byte[] peerPubBytes = readFrame(in);
        PublicKey peerPub = CryptoUtil.decodeDhPublicKey(peerPubBytes);

        KeyPair myKeys = CryptoUtil.generateDhKeyPair(peerPub);
        writeFrame(out, myKeys.getPublic().getEncoded());

        byte[] secret = CryptoUtil.sharedSecret(myKeys.getPrivate(), peerPub);
        byte[] aesKey = CryptoUtil.deriveAesKey(secret);
        return new Channel(socket, in, out, aesKey);
    }

    private static void writeFrame(DataOutputStream out, byte[] data) throws Exception {
        out.writeInt(data.length);
        out.write(data);
        out.flush();
    }

    private static byte[] readFrame(DataInputStream in) throws Exception {
        int len = in.readInt();
        if (len <= 0 || len > MAX_FRAME) {
            throw new EOFException("Khung dữ liệu không hợp lệ: " + len);
        }
        byte[] buf = new byte[len];
        in.readFully(buf);
        return buf;
    }
}