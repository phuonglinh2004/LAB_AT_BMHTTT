package week_04;

import java.awt.Component;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.text.JTextComponent;

/** Lưu và mở nội dung ô văn bản ra tệp UTF-8. */
public final class FileTextIO {

    private FileTextIO() {
    }

    public static String saveText(Component parent, JTextComponent target, String defaultName) {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File(defaultName));
        if (fc.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        try {
            File f = fc.getSelectedFile();
            Files.writeString(f.toPath(), target.getText(), StandardCharsets.UTF_8);
            return f.getAbsolutePath();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(parent, "Lỗi lưu tệp: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            return null;
        }
    }

    public static String openText(Component parent, JTextComponent target) {
        JFileChooser fc = new JFileChooser();
        if (fc.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        try {
            File f = fc.getSelectedFile();
            target.setText(Files.readString(f.toPath(), StandardCharsets.UTF_8));
            return f.getAbsolutePath();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(parent, "Lỗi mở tệp: " + ex.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            return null;
        }
    }
}