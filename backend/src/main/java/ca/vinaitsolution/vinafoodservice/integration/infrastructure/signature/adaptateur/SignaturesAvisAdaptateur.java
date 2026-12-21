package ca.vinaitsolution.vinafoodservice.integration.infrastructure.signature.adaptateur;

import ca.vinaitsolution.vinafoodservice.integration.application.port.SignaturesAvis;
import ca.vinaitsolution.vinafoodservice.integration.application.service.SecretsConnecteurs;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.Connecteur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangeEchoue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ReferenceSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ValeurSecrete;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.VersionsSecret;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Signature des avis entrants (OWASP API2, ADR 0158) : {@code X-Vinafood-Signature: sha256=<hex>}, HMAC-SHA256 de
 * {@code horodatage + "." + corps} par le secret du connecteur lu à chaud au coffre ; comparaison en temps constant. Pendant une
 * rotation (ADR 0188), la version courante et la précédente sont acceptées, toutes deux comparées quel que soit le résultat de la
 * première ; une signature refusée fait relire le coffre, au plus une fois par délai minimal. Sans secret, ou coffre injoignable, aucun
 * avis n'est authentique (refus par défaut, même réponse que toute autre condition, ADR 0158).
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
        Optional<ReferenceSecret> reference = connecteur.parametres().secret();
        if (reference.isEmpty() || !signature.startsWith(PREFIXE)) {
            return false;
        }
        byte[] recue = signature.substring(PREFIXE.length()).getBytes(StandardCharsets.US_ASCII);
        try {
            return concorde(secrets.versions(connecteur.locataire(), reference.get()), horodatage, corps, recue)
                    || secrets.relireSiPermis(connecteur.locataire(), reference.get())
                    .filter(versions -> concorde(versions, horodatage, corps, recue)).isPresent();
        } catch (EchangeEchoue coffre) {
            return false;
        }
    }

    /** Vrai si une des versions acceptées concorde ; chaque version est comparée, en temps constant. */
    private static boolean concorde(VersionsSecret versions, String horodatage, byte[] corps, byte[] recue) {
        boolean concorde = false;
        for (ValeurSecrete version : versions.accepteesEnVerification()) {
            byte[] attendue = HexFormat.of().formatHex(signer(version.valeur(), horodatage, corps)).getBytes(StandardCharsets.US_ASCII);
            concorde |= MessageDigest.isEqual(attendue, recue);
        }
        return concorde;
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
