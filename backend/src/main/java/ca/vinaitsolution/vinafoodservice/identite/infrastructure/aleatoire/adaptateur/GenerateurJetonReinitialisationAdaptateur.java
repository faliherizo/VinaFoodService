package ca.vinaitsolution.vinafoodservice.identite.infrastructure.aleatoire.adaptateur;

import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurJetonReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.JetonReinitialisation;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/**
 * 256 bits imprévisibles ({@link SecureRandom}), en Base64 URL ; empreinte SHA-256 en hexadécimal. Un jeton de cette entropie n'a pas
 * besoin d'un hachage adaptatif : aucune attaque par dictionnaire n'est possible.
 */
public class GenerateurJetonReinitialisationAdaptateur implements GenerateurJetonReinitialisation {

    private static final int OCTETS = 32;
    public static final String SHA_256 = "SHA-256";

    private final SecureRandom aleatoire = new SecureRandom();
    private final String algorithme;

    /** Algorithme d'empreinte désigné à la construction ({@link #SHA_256} en production). */
    public GenerateurJetonReinitialisationAdaptateur(String algorithme) {
        this.algorithme = algorithme;
    }

    @Override
    public JetonReinitialisation nouveau() {
        byte[] octets = new byte[OCTETS];
        aleatoire.nextBytes(octets);
        return new JetonReinitialisation(Base64.getUrlEncoder().withoutPadding().encodeToString(octets));
    }

    @Override
    public String empreinte(JetonReinitialisation jeton) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(algorithme).digest(jeton.reveler().getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException absent) {
            throw new IllegalStateException("algorithme d'empreinte indisponible : " + algorithme, absent);
        }
    }
}
