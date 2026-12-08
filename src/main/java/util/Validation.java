package util;

import java.math.BigDecimal;
import java.sql.Date;

public final class Validation {
    private Validation() {}

    public static String required(String value, String label) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) throw new IllegalArgumentException(label + " wajib diisi");
        return v;
    }

    public static int positiveInt(String value, String label) {
        try {
            int n = Integer.parseInt(required(value, label));
            if (n <= 0) throw new IllegalArgumentException(label + " harus lebih dari 0");
            return n;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + " harus berupa angka bulat");
        }
    }

    public static BigDecimal positiveMoney(String value, String label) {
        try {
            BigDecimal n = new BigDecimal(required(value, label).replace(".", "").replace(",", "."));
            if (n.signum() <= 0) throw new IllegalArgumentException(label + " harus lebih dari 0");
            return n;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + " harus berupa angka");
        }
    }

    public static Date date(String value, String label) {
        try {
            return Date.valueOf(required(value, label));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(label + " harus berformat yyyy-MM-dd");
        }
    }

    /** Email opsional; jika diisi harus berformat benar. Mengembalikan null bila kosong. */
    public static String optionalEmail(String value, String label) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) return null;
        if (v.length() > 100) throw new IllegalArgumentException(label + " maksimal 100 karakter");
        if (!v.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")) {
            throw new IllegalArgumentException(label + " tidak valid (contoh: nama@gmail.com)");
        }
        return v;
    }

    /** Nomor HP opsional; jika diisi hanya angka (boleh diawali +), 8-15 digit. */
    public static String optionalPhone(String value, String label) {
        String v = value == null ? "" : value.trim();
        if (v.isEmpty()) return null;
        if (!v.matches("^\\+?[0-9]{8,15}$")) {
            throw new IllegalArgumentException(label + " harus berupa angka 8-15 digit (contoh: 08123456789)");
        }
        return v;
    }

    public static String maxLength(String value, int max, String label) {
        if (value != null && value.length() > max) {
            throw new IllegalArgumentException(label + " maksimal " + max + " karakter");
        }
        return value;
    }
}
