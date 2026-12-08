package config;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Menambahkan kolom profil pada tabel users (UAS I - Profil Saya) jika belum ada.
 * Aman dijalankan berulang kali, sehingga database lama tetap berfungsi
 * tanpa harus di-import ulang.
 */
public final class SchemaMigration {
    private SchemaMigration() {}

    public static void ensureUserProfileColumns() throws SQLException {
        try (Connection c = Database.getConnection()) {
            addColumn(c, "nama_lengkap", "VARCHAR(100) DEFAULT NULL");
            addColumn(c, "email", "VARCHAR(100) DEFAULT NULL");
            addColumn(c, "no_hp", "VARCHAR(20) DEFAULT NULL");
            addColumn(c, "foto_profil", "MEDIUMBLOB DEFAULT NULL");
            fillDemoProfile(c);
        }
    }

    private static boolean columnExists(Connection c, String column) throws SQLException {
        String sql = "SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'users' AND COLUMN_NAME = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, column);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static void addColumn(Connection c, String column, String definition) throws SQLException {
        if (columnExists(c, column)) return;
        try (Statement st = c.createStatement()) {
            st.executeUpdate("ALTER TABLE users ADD COLUMN " + column + " " + definition);
        }
    }

    /** Mengisi data profil awal untuk akun demo yang masih kosong. */
    private static void fillDemoProfile(Connection c) throws SQLException {
        String[][] demo = {
            {"admin", "Administrator SIKURSUS", "admin@gmail.com", "08123456780"},
            {"admin_demo", "Admin Demo", "admin.demo@gmail.com", "08123456781"},
            {"operator", "Operator SIKURSUS", "operator@gmail.com", "08123456789"},
            {"operator_demo", "Operator Demo", "operator.demo@gmail.com", "08123456788"}
        };
        String sql = "UPDATE users SET nama_lengkap = ?, email = ?, no_hp = ? "
                + "WHERE username = ? AND nama_lengkap IS NULL AND email IS NULL AND no_hp IS NULL";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            for (String[] d : demo) {
                ps.setString(1, d[1]);
                ps.setString(2, d[2]);
                ps.setString(3, d[3]);
                ps.setString(4, d[0]);
                ps.executeUpdate();
            }
        }
    }
}
