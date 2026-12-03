package ca.vinaitsolution.vinafoodservice.identite.infrastructure.cryptographie.adaptateur;

import ca.vinaitsolution.vinafoodservice.identite.application.port.CalculTotp;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretTotp;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;

/**
 * TOTP (RFC 6238) : HMAC-SHA-1 du pas (entier de 64 bits, gros-boutiste), troncature dynamique (RFC 4226 §5.3), 6 chiffres. SHA-1 par
 * compatibilité avec les applications d'authentification courantes ; un HMAC-SHA-1 reste sûr pour cet usage (RFC 6238 §5.2).
 */
public class CalculTotpAdaptateur implements CalculTotp {

    static final int CHIFFRES = 6;
    private static final int MODULO = 1_000_000;
    public static final String HMAC_SHA1 = "HmacSHA1";
    private static final int MASQUE_DECALAGE = 0x0F;
    private static final int MASQUE_SIGNE = 0x7FFFFFFF;

    private final String algorithme;

    /** Algorithme HMAC désigné à la construction ({@link #HMAC_SHA1} en production). */
    public CalculTotpAdaptateur(String algorithme) {
        this.algorithme = algorithme;
    }

    @Override
    public String code(SecretTotp secret, long pas) {
        byte[] empreinte = hmac(secret.reveler(), ByteBuffer.allocate(Long.BYTES).putLong(pas).array());
        int decalage = empreinte[empreinte.length - 1] & MASQUE_DECALAGE;
        int binaire = ByteBuffer.wrap(empreinte, decalage, Integer.BYTES).getInt() & MASQUE_SIGNE;
        return String.format("%0" + CHIFFRES + "d", binaire % MODULO);
    }

    private byte[] hmac(byte[] cle, byte[] message) {
        try {
            Mac mac = Mac.getInstance(algorithme);
            mac.init(new SecretKeySpec(cle, algorithme));
            return mac.doFinal(message);
        } catch (GeneralSecurityException indisponible) {
            throw new IllegalStateException("HMAC indisponible : " + algorithme, indisponible);
        }
    }
}
