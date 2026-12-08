package model;

public class User {
    private final int idUser;
    private final String username;
    private final String role;
    private final boolean aktif;

    // Data profil (UAS I - Profil Saya)
    private final String namaLengkap;
    private final String email;
    private final String noHp;
    private final byte[] fotoProfil;

    /** Konstruktor lama (tetap dipertahankan agar kode lama tidak berubah). */
    public User(int idUser, String username, String role, boolean aktif) {
        this(idUser, username, role, aktif, null, null, null, null);
    }

    public User(int idUser, String username, String role, boolean aktif,
                String namaLengkap, String email, String noHp, byte[] fotoProfil) {
        this.idUser = idUser;
        this.username = username;
        this.role = role;
        this.aktif = aktif;
        this.namaLengkap = namaLengkap;
        this.email = email;
        this.noHp = noHp;
        this.fotoProfil = fotoProfil;
    }

    public int getIdUser() { return idUser; }
    public String getUsername() { return username; }
    public String getRole() { return role; }
    public boolean isAktif() { return aktif; }
    public boolean isAdmin() { return "ADMIN".equalsIgnoreCase(role); }

    public String getNamaLengkap() { return namaLengkap; }
    public String getEmail() { return email; }
    public String getNoHp() { return noHp; }
    public byte[] getFotoProfil() { return fotoProfil; }
    public boolean hasFoto() { return fotoProfil != null && fotoProfil.length > 0; }

    /** Nama yang ditampilkan di UI: nama lengkap jika ada, selain itu username. */
    public String getDisplayName() {
        return namaLengkap == null || namaLengkap.trim().isEmpty() ? username : namaLengkap;
    }
}
