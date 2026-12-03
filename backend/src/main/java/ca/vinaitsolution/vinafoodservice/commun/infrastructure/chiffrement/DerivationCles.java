package ca.vinaitsolution.vinafoodservice.commun.infrastructure.chiffrement;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.UUID;

/**
 * Dérivation de clés HKDF-SHA-256 (RFC 5869) commune aux chiffrements de la plateforme (identifiants patient, ADR 0006 ; contenu
 * en quarantaine, ADR 0042) : extraction avec le tenant pour sel, expansion d'un bloc avec le contexte d'usage. Une seule
 * implémentation, pour que deux usages ne dérivent jamais différemment ; les clés produites ne doivent jamais changer (les
 * valeurs chiffrées et les empreintes enregistrées en dépendent).
 */
public final class DerivationCles {

    private static final String HMAC = "HmacSHA256";

    private DerivationCles() {
    }

    /** Clé de 256 bits propre au tenant et à l'usage {@code contexte}. */
    public static byte[] deriver(byte[] cleMaitresse, UUID tenant, String contexte) {
        byte[] pseudoAleatoire = hmac(octets(tenant), cleMaitresse);
        return hmac(pseudoAleatoire, (contexte + '\u0001').getBytes(StandardCharsets.UTF_8));
    }

    /** HMAC-SHA-256 ; une erreur de l'algorithme (absent de la JVM) est une panne de configuration, non un refus métier. */
    public static byte[] hmac(byte[] cle, byte[] message) {
        return hmac(HMAC, cle, message);
    }

    /** L'algorithme est un paramètre pour que son absence de la JVM reste vérifiable par un essai. */
    static byte[] hmac(String algorithme, byte[] cle, byte[] message) {
        try {
            Mac mac = Mac.getInstance(algorithme);
            mac.init(new SecretKeySpec(cle, algorithme));
            return mac.doFinal(message);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA-256 indisponible", exception);
        }
    }

    /** Les 16 octets d'un UUID, poids forts d'abord. */
    public static byte[] octets(UUID uuid) {
        return ByteBuffer.allocate(Long.BYTES * 2).putLong(uuid.getMostSignificantBits())
                .putLong(uuid.getLeastSignificantBits()).array();
    }
}
