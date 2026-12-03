package ca.vinaitsolution.vinafoodservice.identite.infrastructure.aleatoire.adaptateur;

import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurInvitation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeInvitation;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/** 256 bits imprévisibles, en Base64 URL ; empreinte par l'algorithme désigné à la construction (SHA-256 en production). */
public class GenerateurInvitationAdaptateur implements GenerateurInvitation {

    public static final String SHA_256 = "SHA-256";
    private static final int OCTETS = 32;

    private final SecureRandom aleatoire = new SecureRandom();
    private final String algorithme;

    public GenerateurInvitationAdaptateur(String algorithme) {
        this.algorithme = algorithme;
    }

    @Override
    public CodeInvitation nouveau() {
        byte[] octets = new byte[OCTETS];
        aleatoire.nextBytes(octets);
        return new CodeInvitation(Base64.getUrlEncoder().withoutPadding().encodeToString(octets));
    }

    @Override
    public String empreinte(CodeInvitation code) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(algorithme).digest(code.reveler().getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException absent) {
            throw new IllegalStateException("algorithme d'empreinte indisponible : " + algorithme, absent);
        }
    }
}
