import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.SecureRandom;
import java.util.Base64;

public class HashUtils {
    private static final SecureRandom RNG = new SecureRandom();
    private static final int SALT_LEN = 16, ITERATIONS = 65536, KEY_LEN = 256;

    public static String hashPassword(String password) {
        try {
            byte[] salt = new byte[SALT_LEN];
            RNG.nextBytes(salt);
            byte[] hash = pbkdf2(password.toCharArray(), salt, ITERATIONS, KEY_LEN);
            String saltB64 = Base64.getEncoder().encodeToString(salt);
            String hashB64 = Base64.getEncoder().encodeToString(hash);
            return ITERATIONS + "$" + saltB64 + "$" + hashB64;
        } catch (Exception e) { throw new RuntimeException(e); }
    }

    public static boolean verifyPassword(String password, String stored) {
        try {
            if (stored == null || !stored.contains("$")) return false;
            String[] parts = stored.split("\\$");
            int it = Integer.parseInt(parts[0]);
            byte[] salt = Base64.getDecoder().decode(parts[1]);
            byte[] hash = Base64.getDecoder().decode(parts[2]);
            byte[] calc = pbkdf2(password.toCharArray(), salt, it, hash.length * 8);
            if (calc.length != hash.length) return false;
            int diff = 0;
            for (int i = 0; i < hash.length; i++) diff |= hash[i] ^ calc[i];
            return diff == 0;
        } catch (Exception e) { return false; }
    }

    private static byte[] pbkdf2(char[] password, byte[] salt, int iterations, int keyLen) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, keyLen);
        SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
        return skf.generateSecret(spec).getEncoded();
    }
}
