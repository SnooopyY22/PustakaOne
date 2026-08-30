package com.pustakaone.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Utility untuk hashing dan verifikasi password.
 * Password TIDAK PERNAH disimpan/dibandingkan dalam bentuk plain text.
 */
public class PasswordUtil {

    private PasswordUtil() {
    }

    /** Dipanggil saat register user baru / admin membuat akun. */
    public static String hash(String plainPassword) {
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(12));
    }

    /** Dipanggil saat proses login, membandingkan input user dengan hash di database. */
    public static boolean verify(String plainPassword, String hashedPassword) {
        return BCrypt.checkpw(plainPassword, hashedPassword);
    }
}
