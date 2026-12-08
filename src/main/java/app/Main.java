package app;

import config.SchemaMigration;
import javax.swing.SwingUtilities;
import view.LoginFrame;

public class Main {
    public static void main(String[] args) {
        // Memastikan kolom profil (UAS I) tersedia pada tabel users.
        try {
            SchemaMigration.ensureUserProfileColumns();
        } catch (Exception ex) {
            System.err.println("Peringatan: migrasi kolom profil gagal - " + ex.getMessage());
        }
        SwingUtilities.invokeLater(
            () -> new LoginFrame().setVisible(true));
    }
}
