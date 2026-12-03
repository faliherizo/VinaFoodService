package ca.vinaitsolution.vinafoodservice.audit.infrastructure.empreinte.adaptateur;

import ca.vinaitsolution.vinafoodservice.audit.application.port.CalculEmpreinte;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Empreinte de la chaîne du journal (MT-05, règle 3) : algorithme désigné à la construction (SHA-256 en production). */
public class EmpreinteSha256Adaptateur implements CalculEmpreinte {

    public static final String SHA_256 = "SHA-256";

    private final String algorithme;

    public EmpreinteSha256Adaptateur(String algorithme) {
        this.algorithme = algorithme;
    }

    @Override
    public String empreinte(String texte) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(algorithme).digest(texte.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException absent) {
            throw new IllegalStateException("algorithme d'empreinte indisponible : " + algorithme, absent);
        }
    }
}
