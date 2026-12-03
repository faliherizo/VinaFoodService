package ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.proprietes.ProprietesSessionLocale;

import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.Objects;

/**
 * Paire de clés RSA des sessions par compte local (ADR 0039) : la clé privée signe (module identite), la clé publique vérifie
 * (chaîne de décodage commune). Aucun secret partagé ; la clé privée n'apparaît jamais dans {@code toString()}.
 */
public final class CleSessionLocale {

    static final int TAILLE = 2048;
    private static final String RSA = "RSA";

    private final KeyPair paire;
    private final ProprietesSessionLocale proprietes;

    private CleSessionLocale(KeyPair paire, ProprietesSessionLocale proprietes) {
        this.paire = paire;
        this.proprietes = proprietes;
    }

    /**
     * Hors développement et essais (ADR 0039) : la clé doit venir du coffre, partagée par toutes les instances ; une paire propre à
     * chaque instance ferait refuser au hasard les sessions signées par une autre.
     */
    public static CleSessionLocale exigee(ProprietesSessionLocale proprietes) {
        if (proprietes.clePrivee().isBlank()) {
            throw new IllegalStateException("Clé privée des sessions locales absente : VINAFOOD_SESSION_LOCALE_CLE_PRIVEE");
        }
        return depuis(proprietes);
    }

    /** Clé fournie (PEM PKCS#8), sinon une paire éphémère générée maintenant (développement local et essais). */
    public static CleSessionLocale depuis(ProprietesSessionLocale proprietes) {
        Objects.requireNonNull(proprietes, "proprietes");
        try {
            KeyPair paire = proprietes.clePrivee().isBlank() ? generer() : lire(proprietes.clePrivee());
            return new CleSessionLocale(paire, proprietes);
        } catch (GeneralSecurityException | IllegalArgumentException invalide) {
            throw new IllegalStateException("Clé privée des sessions locales illisible (PKCS#8 RSA attendu)", invalide);
        }
    }

    private static KeyPair generer() throws GeneralSecurityException {
        KeyPairGenerator generateur = KeyPairGenerator.getInstance(RSA);
        generateur.initialize(TAILLE);
        return generateur.generateKeyPair();
    }

    private static KeyPair lire(String pem) throws GeneralSecurityException {
        String base64 = pem.replaceAll("-----(BEGIN|END) PRIVATE KEY-----", "").replaceAll("\\s", "");
        KeyFactory fabrique = KeyFactory.getInstance(RSA);
        RSAPrivateCrtKey privee = (RSAPrivateCrtKey) fabrique.generatePrivate(
                new PKCS8EncodedKeySpec(Base64.getDecoder().decode(base64.getBytes(StandardCharsets.US_ASCII))));
        if (privee.getModulus().bitLength() < TAILLE) {
            throw new IllegalArgumentException("clé RSA de moins de " + TAILLE + " bits");
        }
        BigInteger exposant = privee.getPublicExponent();
        return new KeyPair(fabrique.generatePublic(new RSAPublicKeySpec(privee.getModulus(), exposant)), privee);
    }

    public KeyPair paire() {
        return paire;
    }

    public RSAPublicKey clePublique() {
        return (RSAPublicKey) paire.getPublic();
    }

    public String emetteur() {
        return proprietes.emetteur();
    }

    public String audience() {
        return proprietes.audience();
    }

    public Duration duree() {
        return proprietes.duree();
    }

    @Override
    public String toString() {
        return "CleSessionLocale[emetteur=" + emetteur() + ", ***]";
    }
}
