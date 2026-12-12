
package sn.isep.marketplace.util;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

import java.security.NoSuchAlgorithmException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.util.Base64;

public class HachageMotDePasse {

    private static final int ITERATIONS = 600_000;
    private static final int KEY_LENGTH = 256;
    private static final int SALT_LENGTH = 16;

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";

    private HachageMotDePasse() {
        // Empêche l'instanciation de cette classe utilitaire.
    }

    /**
     * Génère un sel aléatoire.
     */
    public static String genererSel() {
        byte[] sel = new byte[SALT_LENGTH];

        SecureRandom random = new SecureRandom();
        random.nextBytes(sel);

        return Base64.getEncoder().encodeToString(sel);
    }

    /**
     * Hache un mot de passe avec PBKDF2.
     */
    public static String hacher(char[] motDePasse, String sel)
            throws NoSuchAlgorithmException, InvalidKeySpecException {

        byte[] selBytes = Base64.getDecoder().decode(sel);

        PBEKeySpec spec = new PBEKeySpec(
                motDePasse,
                selBytes,
                ITERATIONS,
                KEY_LENGTH);

        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance(ALGORITHM);

            byte[] hash = factory.generateSecret(spec).getEncoded();

            return Base64.getEncoder().encodeToString(hash);

        } finally {
            spec.clearPassword();
        }
    }

    /**
     * Vérifie si le mot de passe fourni correspond au hash enregistré.
     */
    public static boolean verifier(
            char[] motDePasse,
            String sel,
            String hashEnregistre) throws NoSuchAlgorithmException, InvalidKeySpecException {

        String hashCalcule = hacher(motDePasse, sel);

        byte[] hash1 = Base64.getDecoder().decode(hashCalcule);
        byte[] hash2 = Base64.getDecoder().decode(hashEnregistre);

        return MessageDigest.isEqual(hash1, hash2);
    }
}
