package dev.vape.client.auth;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/** Logowanie na starcie: kod dostepu sprawdzany przez hash SHA-256 (sam kod nie jest zapisany w pliku). */
public final class VapeAuth {
    private VapeAuth() {}

    private static final String CODE_HASH = "0c083f9747a925065a6825bb96e88baca388abb941a1df6a057c5cf0c9269946";

    /** czy kod zostal juz poprawnie wpisany w tej sesji gry */
    public static boolean authenticated;

    /** znacznik czasu startu animacji wygaszania czerni w menu glownym po zalogowaniu */
    public static long fadeStart;

    public static boolean check(String code) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(code.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString().equals(CODE_HASH);
        } catch (Exception e) {
            return false;
        }
    }
}
