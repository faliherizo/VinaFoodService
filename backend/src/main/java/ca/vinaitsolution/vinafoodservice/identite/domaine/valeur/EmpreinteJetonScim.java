package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;
import java.util.regex.Pattern;

/** Empreinte SHA-256 du secret SCIM, seule conservée ; la comparaison se fait en temps constant (ADR 0111). */
public record EmpreinteJetonScim(String valeur) {

    static final String ALGORITHME = "SHA-256";
    private static final Pattern FORMAT = Pattern.compile("[0-9a-f]{64}");

    public EmpreinteJetonScim {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw new IllegalArgumentException("Empreinte SHA-256 attendue");
        }
    }

    public static EmpreinteJetonScim de(SecretScim secret) {
        return new EmpreinteJetonScim(HexFormat.of().formatHex(condenser(ALGORITHME, secret)));
    }

    public boolean correspond(SecretScim secret) {
        return MessageDigest.isEqual(HexFormat.of().parseHex(valeur), condenser(ALGORITHME, Objects.requireNonNull(secret, "secret")));
    }

    /** SHA-256 est exigé de toute JVM : un algorithme absent est une erreur de plateforme, jamais un refus d'authentification. */
    static byte[] condenser(String algorithme, SecretScim secret) {
        try {
            return MessageDigest.getInstance(algorithme).digest(secret.valeur().getBytes(StandardCharsets.US_ASCII));
        } catch (NoSuchAlgorithmException absent) {
            throw new IllegalStateException("Algorithme de condensation absent : " + algorithme, absent);
        }
    }
}
