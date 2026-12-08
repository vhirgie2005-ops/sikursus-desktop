package dao;

import config.Database;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import model.User;
import util.PasswordUtil;

public class UserDAO {
    private static final String PROFILE_COLUMNS =
            "id_user,username,role,aktif,nama_lengkap,email,no_hp,foto_profil";

    private User mapProfile(ResultSet rs) throws SQLException {
        return new User(rs.getInt("id_user"), rs.getString("username"), rs.getString("role"),
                rs.getBoolean("aktif"), rs.getString("nama_lengkap"), rs.getString("email"),
                rs.getString("no_hp"), rs.getBytes("foto_profil"));
    }

    public User authenticate(String username, char[] password) throws SQLException {
        String sql = "SELECT " + PROFILE_COLUMNS + ",password_hash FROM users WHERE username=? AND aktif=1";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next() && PasswordUtil.verify(password, rs.getString("password_hash"))) {
                    return mapProfile(rs);
                }
            }
        }
        return null;
    }

    /** Mengambil data profil lengkap (termasuk foto) berdasarkan id user. */
    public User findById(int idUser) throws SQLException {
        String sql = "SELECT " + PROFILE_COLUMNS + " FROM users WHERE id_user=?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, idUser);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapProfile(rs) : null;
            }
        }
    }

    /**
     * Menyimpan perubahan profil milik user sendiri.
     * @param fotoChanged true bila foto diganti/dihapus; foto null berarti foto dihapus.
     */
    public boolean updateProfile(int idUser, String namaLengkap, String email, String noHp,
                                 boolean fotoChanged, byte[] foto) throws SQLException {
        String sql = fotoChanged
                ? "UPDATE users SET nama_lengkap=?,email=?,no_hp=?,foto_profil=? WHERE id_user=?"
                : "UPDATE users SET nama_lengkap=?,email=?,no_hp=? WHERE id_user=?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, namaLengkap);
            ps.setString(2, email);
            ps.setString(3, noHp);
            if (fotoChanged) {
                if (foto == null || foto.length == 0) ps.setNull(4, java.sql.Types.BLOB);
                else ps.setBytes(4, foto);
                ps.setInt(5, idUser);
            } else {
                ps.setInt(4, idUser);
            }
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Alur ganti password: cek password lama -> validasi password baru -> hash -> update database.
     * Pelanggaran validasi dilaporkan lewat IllegalArgumentException (pesan siap tampil).
     */
    public void changePassword(int idUser, char[] oldPw, char[] newPw, char[] confirmPw) throws SQLException {
        String stored = null;
        try (Connection c = Database.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT password_hash FROM users WHERE id_user=?")) {
            ps.setInt(1, idUser);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) stored = rs.getString(1);
            }
        }
        if (stored == null) throw new IllegalArgumentException("Akun tidak ditemukan");
        if (oldPw == null || oldPw.length == 0 || !PasswordUtil.verify(oldPw, stored)) {
            throw new IllegalArgumentException("Password lama salah");
        }
        if (newPw == null || newPw.length == 0) {
            throw new IllegalArgumentException("Password baru tidak boleh kosong");
        }
        if (!Arrays.equals(newPw, confirmPw)) {
            throw new IllegalArgumentException("Konfirmasi password baru tidak sama");
        }
        if (Arrays.equals(newPw, oldPw)) {
            throw new IllegalArgumentException("Password baru tidak boleh sama dengan password lama");
        }
        if (newPw.length < 6) {
            throw new IllegalArgumentException("Password baru minimal 6 karakter");
        }
        if (!resetPassword(idUser, newPw)) {
            throw new IllegalStateException("Password gagal diperbarui");
        }
    }

    public List<User> findAll() throws SQLException {
        List<User> out = new ArrayList<>();
        String sql = "SELECT id_user,username,role,aktif FROM users ORDER BY username";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql); ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(new User(rs.getInt(1), rs.getString(2), rs.getString(3), rs.getBoolean(4)));
        }
        return out;
    }

    public void create(String username, char[] password, String role, boolean aktif) throws SQLException {
        String sql = "INSERT INTO users(username,password_hash,role,aktif) VALUES (?,?,?,?)";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, PasswordUtil.hash(password));
            ps.setString(3, role);
            ps.setBoolean(4, aktif);
            ps.executeUpdate();
        }
    }

    public boolean updateRoleStatus(int id, String role, boolean aktif) throws SQLException {
        String sql = "UPDATE users SET role=?,aktif=? WHERE id_user=?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, role); ps.setBoolean(2, aktif); ps.setInt(3, id);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean resetPassword(int id, char[] password) throws SQLException {
        String sql = "UPDATE users SET password_hash=? WHERE id_user=?";
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, PasswordUtil.hash(password)); ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        try (Connection c = Database.getConnection(); PreparedStatement ps = c.prepareStatement("DELETE FROM users WHERE id_user=?")) {
            ps.setInt(1, id); return ps.executeUpdate() > 0;
        }
    }
}
