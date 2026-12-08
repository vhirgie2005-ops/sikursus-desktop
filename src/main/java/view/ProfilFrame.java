package view;

import dao.UserDAO;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.Arrays;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import model.User;
import util.UserSession;
import util.Validation;

/**
 * Halaman "Profil Saya" (UAS I).
 * Data profil diambil langsung dari session user yang sedang login,
 * sehingga user tidak perlu memilih datanya dari tabel.
 */
public class ProfilFrame extends JFrame {
    private static final int MAX_FOTO_BYTES = 5 * 1024 * 1024;
    private static final int FOTO_SIZE = 300;

    private final UserDAO dao = new UserDAO();
    private final Runnable onSaved;

    // Informasi akun (hanya baca)
    private final JTextField txtUsername = new JTextField();
    private final JTextField txtRole = new JTextField();
    private final JTextField txtStatus = new JTextField();

    // Data profil (dapat diubah)
    private final JTextField txtNama = new JTextField();
    private final JTextField txtEmail = new JTextField();
    private final JTextField txtHp = new JTextField();
    private final AvatarPanel avatar = new AvatarPanel();

    // Form ganti password
    private final JPasswordField pwdLama = new JPasswordField();
    private final JPasswordField pwdBaru = new JPasswordField();
    private final JPasswordField pwdKonfirmasi = new JPasswordField();
    private final JCheckBox chkLihat = new JCheckBox("Tampilkan password");

    private int idUser;
    private byte[] fotoBaru;          // foto yang dipilih tetapi belum disimpan
    private boolean fotoBerubah;      // true jika foto diganti / dihapus

    public ProfilFrame() {
        this(null);
    }

    public ProfilFrame(Runnable onSaved) {
        super("Profil Saya - SIKURSUS Desktop");
        this.onSaved = onSaved;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        ViewUtil.setupFrame(this, 1000, 740);
        build();
        loadFromSession();
    }

    private void build() {
        JPanel root = ViewUtil.root("Profil Saya");
        JPanel body = ViewUtil.body();

        // ---------- Kartu kiri: data profil ----------
        JButton pilihFoto = ViewUtil.updateButton("Pilih Foto");
        JButton hapusFoto = ViewUtil.dangerButton("Hapus Foto");
        JPanel fotoButtons = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 4));
        fotoButtons.setBackground(ViewUtil.CARD);
        fotoButtons.add(pilihFoto);
        fotoButtons.add(hapusFoto);

        JPanel fotoBox = new JPanel(new BorderLayout(0, 4));
        fotoBox.setBackground(ViewUtil.CARD);
        fotoBox.add(avatar, BorderLayout.CENTER);
        fotoBox.add(fotoButtons, BorderLayout.SOUTH);
        JLabel fotoNote = ViewUtil.note("Foto JPG / PNG (disimpan saat klik Simpan Perubahan)");
        fotoNote.setHorizontalAlignment(SwingConstants.CENTER);
        fotoBox.add(fotoNote, BorderLayout.NORTH);
        fotoBox.setPreferredSize(new Dimension(100, 205));

        JPanel form = ViewUtil.formPanel();
        form.setBackground(ViewUtil.CARD);
        ViewUtil.addFormRow(form, 0, "Username", txtUsername);
        ViewUtil.addFormRow(form, 1, "Role", txtRole);
        ViewUtil.addFormRow(form, 2, "Status Akun", txtStatus);
        ViewUtil.addFormRow(form, 3, "Nama Lengkap", txtNama);
        ViewUtil.addFormRow(form, 4, "Email", txtEmail);
        ViewUtil.addFormRow(form, 5, "Nomor HP", txtHp);
        for (JTextField f : new JTextField[]{txtUsername, txtRole, txtStatus}) {
            f.setEditable(false);
            f.setFocusable(false);
            f.setBackground(new Color(249, 224, 234));
            f.setPreferredSize(new Dimension(260, 34));
        }
        for (JTextField f : new JTextField[]{txtNama, txtEmail, txtHp}) {
            f.setPreferredSize(new Dimension(260, 34));
        }

        JButton simpan = ViewUtil.primaryButton("Simpan Perubahan");
        JButton muat = ViewUtil.neutralButton("Batalkan");

        JPanel profilBox = new JPanel(new BorderLayout(0, 6));
        profilBox.setBackground(ViewUtil.CARD);
        profilBox.add(fotoBox, BorderLayout.NORTH);
        profilBox.add(form, BorderLayout.CENTER);
        JPanel profilAction = ViewUtil.actionPanel(simpan, muat);
        profilAction.setBackground(ViewUtil.CARD);
        profilBox.add(profilAction, BorderLayout.SOUTH);

        // ---------- Kartu kanan: ganti password ----------
        JPanel pwdForm = ViewUtil.formPanel();
        pwdForm.setBackground(ViewUtil.CARD);
        ViewUtil.addFormRow(pwdForm, 0, "Password Lama", pwdLama);
        ViewUtil.addFormRow(pwdForm, 1, "Password Baru", pwdBaru);
        ViewUtil.addFormRow(pwdForm, 2, "Konfirmasi Password Baru", pwdKonfirmasi);
        for (JPasswordField f : new JPasswordField[]{pwdLama, pwdBaru, pwdKonfirmasi}) {
            f.setPreferredSize(new Dimension(220, 34));
        }
        chkLihat.setBackground(ViewUtil.CARD);
        chkLihat.setForeground(ViewUtil.TEXT);
        chkLihat.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        GridBagConstraints cc = new GridBagConstraints();
        cc.gridx = 1; cc.gridy = 3; cc.anchor = GridBagConstraints.WEST;
        pwdForm.add(chkLihat, cc);

        JButton gantiPwd = ViewUtil.successButton("Ganti Password");
        JButton kosongkan = ViewUtil.neutralButton("Reset Form");
        JPanel pwdAction = ViewUtil.actionPanel(gantiPwd, kosongkan);
        pwdAction.setBackground(ViewUtil.CARD);

        JPanel aturan = new JPanel();
        aturan.setLayout(new BoxLayout(aturan, BoxLayout.Y_AXIS));
        aturan.setBackground(ViewUtil.CARD);
        aturan.setBorder(new EmptyBorder(6, 2, 0, 2));
        aturan.add(ViewUtil.note("Ketentuan password baru:"));
        aturan.add(ViewUtil.note("- Password lama harus benar"));
        aturan.add(ViewUtil.note("- Tidak boleh kosong dan minimal 6 karakter"));
        aturan.add(ViewUtil.note("- Konfirmasi harus sama dengan password baru"));
        aturan.add(ViewUtil.note("- Tidak boleh sama dengan password lama"));

        JPanel pwdBox = new JPanel(new BorderLayout(0, 6));
        pwdBox.setBackground(ViewUtil.CARD);
        pwdBox.add(pwdForm, BorderLayout.NORTH);
        pwdBox.add(pwdAction, BorderLayout.CENTER);
        pwdBox.add(aturan, BorderLayout.SOUTH);
        JPanel pwdWrap = new JPanel(new BorderLayout());
        pwdWrap.setBackground(ViewUtil.CARD);
        pwdWrap.add(pwdBox, BorderLayout.NORTH);

        JPanel columns = new JPanel(new GridLayout(1, 2, 16, 0));
        columns.setBackground(ViewUtil.BG);
        columns.add(ViewUtil.section("Data Profil", profilBox));
        columns.add(ViewUtil.section("Ganti Password", pwdWrap));

        JScrollPane scroll = new JScrollPane(columns);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(ViewUtil.BG);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        body.add(scroll, BorderLayout.CENTER);
        root.add(body, BorderLayout.CENTER);
        setContentPane(root);

        pilihFoto.addActionListener(e -> pilihFoto());
        hapusFoto.addActionListener(e -> hapusFoto());
        simpan.addActionListener(e -> simpanProfil());
        muat.addActionListener(e -> loadFromSession());
        gantiPwd.addActionListener(e -> gantiPassword());
        kosongkan.addActionListener(e -> clearPasswordForm());
        chkLihat.addActionListener(e -> {
            char echo = chkLihat.isSelected() ? (char) 0 : '\u2022';
            pwdLama.setEchoChar(echo);
            pwdBaru.setEchoChar(echo);
            pwdKonfirmasi.setEchoChar(echo);
        });
        getRootPane().setDefaultButton(simpan);
    }

    // ------------------------------------------------------------------
    // Memuat data dari session
    // ------------------------------------------------------------------
    private void loadFromSession() {
        User session = UserSession.getCurrentUser();
        if (session == null) {
            JOptionPane.showMessageDialog(this, "Sesi login tidak ditemukan. Silakan login kembali.");
            dispose();
            return;
        }
        idUser = session.getIdUser();
        try {
            User u = dao.findById(idUser);
            if (u == null) {
                JOptionPane.showMessageDialog(this, "Data akun tidak ditemukan di database.");
                dispose();
                return;
            }
            UserSession.setCurrentUser(u);   // sinkronkan session dengan data terbaru
            tampilkan(u);
        } catch (SQLException ex) {
            ViewUtil.sqlError(this, "Memuat profil", ex);
        }
    }

    private void tampilkan(User u) {
        txtUsername.setText(u.getUsername());
        txtRole.setText(u.getRole());
        txtStatus.setText(u.isAktif() ? "Aktif" : "Nonaktif");
        txtNama.setText(u.getNamaLengkap() == null ? "" : u.getNamaLengkap());
        txtEmail.setText(u.getEmail() == null ? "" : u.getEmail());
        txtHp.setText(u.getNoHp() == null ? "" : u.getNoHp());
        fotoBaru = null;
        fotoBerubah = false;
        avatar.setFoto(u.hasFoto() ? decode(u.getFotoProfil()) : null, u.getDisplayName());
    }

    // ------------------------------------------------------------------
    // Foto profil
    // ------------------------------------------------------------------
    private void pilihFoto() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Pilih Foto Profil");
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.addChoosableFileFilter(new FileNameExtensionFilter("Gambar (JPG, PNG, GIF)", "jpg", "jpeg", "png", "gif"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();
        try {
            if (file.length() > MAX_FOTO_BYTES) {
                throw new IllegalArgumentException("Ukuran foto maksimal 5 MB");
            }
            BufferedImage src = ImageIO.read(file);
            if (src == null) throw new IllegalArgumentException("File yang dipilih bukan gambar yang valid");
            BufferedImage kecil = resize(src);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(kecil, "png", out);
            fotoBaru = out.toByteArray();
            fotoBerubah = true;
            avatar.setFoto(kecil, displayName());
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Foto Profil", JOptionPane.WARNING_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Gagal membaca foto: " + ex.getMessage(),
                    "Foto Profil", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void hapusFoto() {
        fotoBaru = null;
        fotoBerubah = true;
        avatar.setFoto(null, displayName());
    }

    private String displayName() {
        String n = txtNama.getText().trim();
        return n.isEmpty() ? txtUsername.getText() : n;
    }

    /** Memperkecil gambar (maks 300x300, rasio tetap) agar ukuran di database kecil. */
    private static BufferedImage resize(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        double scale = Math.min(1.0, Math.min((double) FOTO_SIZE / w, (double) FOTO_SIZE / h));
        int nw = Math.max(1, (int) Math.round(w * scale));
        int nh = Math.max(1, (int) Math.round(h * scale));
        BufferedImage out = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(src, 0, 0, nw, nh, null);
        g.dispose();
        return out;
    }

    private static BufferedImage decode(byte[] data) {
        try {
            return ImageIO.read(new ByteArrayInputStream(data));
        } catch (IOException ex) {
            return null;
        }
    }

    // ------------------------------------------------------------------
    // Bagian A - Edit profil
    // ------------------------------------------------------------------
    private void simpanProfil() {
        try {
            String nama = Validation.required(txtNama.getText(), "Nama lengkap");
            Validation.maxLength(nama, 100, "Nama lengkap");
            String email = Validation.optionalEmail(txtEmail.getText(), "Email");
            String hp = Validation.optionalPhone(txtHp.getText(), "Nomor HP");

            boolean ok = dao.updateProfile(idUser, nama, email, hp, fotoBerubah, fotoBaru);
            if (!ok) {
                JOptionPane.showMessageDialog(this, "Perubahan tidak tersimpan: akun tidak ditemukan.",
                        "Profil Saya", JOptionPane.WARNING_MESSAGE);
                return;
            }
            User terbaru = dao.findById(idUser);
            if (terbaru != null) {
                UserSession.setCurrentUser(terbaru);
                tampilkan(terbaru);
            }
            if (onSaved != null) onSaved.run();
            JOptionPane.showMessageDialog(this, "Profil berhasil diperbarui.",
                    "Profil Saya", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            ViewUtil.sqlError(this, "Menyimpan profil", ex);
        }
    }

    // ------------------------------------------------------------------
    // Bagian B - Ganti password
    // ------------------------------------------------------------------
    private void gantiPassword() {
        char[] lama = pwdLama.getPassword();
        char[] baru = pwdBaru.getPassword();
        char[] konfirmasi = pwdKonfirmasi.getPassword();
        try {
            dao.changePassword(idUser, lama, baru, konfirmasi);
            clearPasswordForm();
            JOptionPane.showMessageDialog(this,
                    "Password berhasil diganti.\nGunakan password baru saat login berikutnya.",
                    "Ganti Password", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validasi", JOptionPane.WARNING_MESSAGE);
        } catch (SQLException ex) {
            ViewUtil.sqlError(this, "Mengganti password", ex);
        } finally {
            Arrays.fill(lama, '\0');
            Arrays.fill(baru, '\0');
            Arrays.fill(konfirmasi, '\0');
        }
    }

    private void clearPasswordForm() {
        pwdLama.setText("");
        pwdBaru.setText("");
        pwdKonfirmasi.setText("");
        chkLihat.setSelected(false);
        char echo = '\u2022';
        pwdLama.setEchoChar(echo);
        pwdBaru.setEchoChar(echo);
        pwdKonfirmasi.setEchoChar(echo);
        pwdLama.requestFocus();
    }

    // ------------------------------------------------------------------
    // Komponen foto bulat (inisial nama jika belum ada foto)
    // ------------------------------------------------------------------
    private static class AvatarPanel extends JPanel {
        private BufferedImage foto;
        private String nama = "";

        AvatarPanel() {
            setBackground(ViewUtil.CARD);
            setPreferredSize(new Dimension(120, 120));
        }

        void setFoto(BufferedImage foto, String nama) {
            this.foto = foto;
            this.nama = nama == null ? "" : nama;
            repaint();
        }

        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            int d = Math.min(getWidth(), getHeight()) - 8;
            int x = (getWidth() - d) / 2;
            int y = (getHeight() - d) / 2;
            Shape circle = new Ellipse2D.Double(x, y, d, d);
            if (foto != null) {
                Shape old = g.getClip();
                g.setClip(circle);
                int side = Math.min(foto.getWidth(), foto.getHeight());
                int sx = (foto.getWidth() - side) / 2;
                int sy = (foto.getHeight() - side) / 2;
                g.drawImage(foto, x, y, x + d, y + d, sx, sy, sx + side, sy + side, null);
                g.setClip(old);
            } else {
                g.setColor(ViewUtil.PRIMARY);
                g.fill(circle);
                g.setColor(Color.WHITE);
                g.setFont(new Font("Segoe UI", Font.BOLD, d / 3));
                String ini = inisial();
                FontMetrics fm = g.getFontMetrics();
                g.drawString(ini, x + (d - fm.stringWidth(ini)) / 2, y + (d + fm.getAscent() - fm.getDescent()) / 2);
            }
            g.setColor(ViewUtil.BORDER);
            g.setStroke(new BasicStroke(2f));
            g.draw(circle);
            g.dispose();
        }

        private String inisial() {
            String[] parts = nama.trim().split("\\s+");
            StringBuilder sb = new StringBuilder();
            for (String p : parts) {
                if (!p.isEmpty() && sb.length() < 2) sb.append(Character.toUpperCase(p.charAt(0)));
            }
            return sb.length() == 0 ? "?" : sb.toString();
        }
    }
}
