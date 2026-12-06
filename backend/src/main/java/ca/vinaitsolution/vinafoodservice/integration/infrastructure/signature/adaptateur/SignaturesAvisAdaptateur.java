package ca.vinaitsolution.vinafoodservice.integration.infrastructure.signature.adaptateur;

import ca.vinaitsolution.vinafoodservice.integration.application.port.SignaturesAvis;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.secret.SecretsConnecteurs;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Signature des avis entrants (OWASP API2, ADR 0158) : {@code X-Vinafood-Signature: sha256=<hex>}, HMAC-SHA256 de
 * {@code horodatage + "." + corps} par le secret du connecteur lu au coffre ; comparaison en temps constant. Sans secret, aucun avis
 * n'est authentique (refus par défaut).
 */
public class SignaturesAvisAdaptateur implements SignaturesAvis {

    static final String PREFIXE = "sha256=";
    static final String ALGORITHME = "HmacSHA256";

    private final SecretsConnecteurs secrets;

    public SignaturesAvisAdaptateur(SecretsConnecteurs secrets) {
        this.secrets = secrets;
    }

    @Override
    public boolean estAuthentique(Connecteur connecteur, String horodatage, String signature, byte[] corps) {
        Optional<String> secret = connecteur.parametres().secret().flatMap(reference -> secrets.secret(connecteur.locataire(), reference));
        if (secret.isEmpty() || !signature.startsWith(PREFIXE)) {
            return false;
        }
        byte[] attendue = HexFormat.of().formatHex(signer(secret.get(), horodatage, corps)).getBytes(StandardCharsets.US_ASCII);
        return MessageDigest.isEqual(attendue, signature.substring(PREFIXE.length()).getBytes(StandardCharsets.US_ASCII));
    }

    /** HMAC-SHA256 de {@code horodatage + "." + corps} ; publié pour les fournisseurs et les essais. */
    public static byte[] signer(String secret, String horodatage, byte[] corps) {
        return signer(ALGORITHME, secret, horodatage, corps);
    }

    /** L'algorithme est un paramètre pour éprouver le cas, impossible en production, d'un JDK sans HMAC-SHA256. */
    static byte[] signer(String algorithme, String secret, String horodatage, byte[] corps) {
        try {
            Mac mac = Mac.getInstance(algorithme);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), algorithme));
            mac.update((horodatage + ".").getBytes(StandardCharsets.US_ASCII));
            return mac.doFinal(corps);
        } catch (GeneralSecurityException indisponible) {
            throw new IllegalStateException(algorithme + " indisponible", indisponible);
        }
    }
}
