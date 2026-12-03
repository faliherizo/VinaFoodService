package ca.vinaitsolution.vinafoodservice.identite.infrastructure.aleatoire.adaptateur;

import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretTotp;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Aléatoire du second facteur ({@link SecureRandom}) : secret TOTP de 160 bits ; codes de secours de 16 caractères Base32 (80 bits),
 * dont seule l'empreinte SHA-256 est conservée — leur entropie rend inutile un hachage adaptatif.
 */
public class GenerateurSecondFacteurAdaptateur implements GenerateurSecondFacteur {

    static final int CARACTERES_CODE = 16;
    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

    public static final String SHA_256 = "SHA-256";

    private final SecureRandom aleatoire = new SecureRandom();
    private final String algorithme;

    /** Algorithme d'empreinte désigné à la construction ({@link #SHA_256} en production). */
    public GenerateurSecondFacteurAdaptateur(String algorithme) {
        this.algorithme = algorithme;
    }

    @Override
    public SecretTotp secret() {
        byte[] octets = new byte[SecretTotp.OCTETS];
        aleatoire.nextBytes(octets);
        return new SecretTotp(octets);
    }

    @Override
    public List<String> codesSecours(int nombre) {
        Set<String> codes = new LinkedHashSet<>();
        while (codes.size() < nombre) {
            StringBuilder code = new StringBuilder(CARACTERES_CODE);
            for (int rang = 0; rang < CARACTERES_CODE; rang++) {
                code.append(ALPHABET.charAt(aleatoire.nextInt(ALPHABET.length())));
            }
            codes.add(code.toString());
        }
        return List.copyOf(codes);
    }

    @Override
    public String empreinte(String codeSecours) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(algorithme).digest(codeSecours.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException absent) {
            throw new IllegalStateException("algorithme d'empreinte indisponible : " + algorithme, absent);
        }
    }
}
