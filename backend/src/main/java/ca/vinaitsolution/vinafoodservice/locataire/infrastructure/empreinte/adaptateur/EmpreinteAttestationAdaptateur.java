package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.empreinte.adaptateur;

import ca.vinaitsolution.vinafoodservice.locataire.application.port.EmpreinteAttestation;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Empreinte de l'attestation de destruction (MT-09 b, règle 4) : algorithme désigné à la construction (SHA-256 en production). */
public class EmpreinteAttestationAdaptateur implements EmpreinteAttestation {

    public static final String SHA_256 = "SHA-256";

    private final String algorithme;

    public EmpreinteAttestationAdaptateur(String algorithme) {
        this.algorithme = algorithme;
    }

    @Override
    public String sha256(String contenu) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(algorithme).digest(contenu.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException absent) {
            throw new IllegalStateException("algorithme d'empreinte indisponible : " + algorithme, absent);
        }
    }
}
