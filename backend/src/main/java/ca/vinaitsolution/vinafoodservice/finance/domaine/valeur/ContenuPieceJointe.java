package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Règle d'admission du fichier joint à une demande (VF-41, ADR 0169) : de 1 octet à 5 Mio, puis PDF, JPEG ou PNG reconnu par ses
 * octets ; un PDF porteur de contenu actif (script, action de lancement, fichier incorporé, média enrichi) est refusé, y compris sous
 * un nom échappé en hexadécimal ({@code /J#61vaScript}). La taille se juge avant le format, le format avant le contenu. Le fichier
 * n'est pas réencodé : son empreinte SHA-256 est conservée pour attester qu'il n'a pas changé.
 */
public final class ContenuPieceJointe {

    public static final String CHAMP = "fichier";
    public static final String TAILLE_INVALIDE = "finance.piece-jointe.taille-invalide";
    public static final String FORMAT_INVALIDE = "finance.piece-jointe.format-invalide";
    public static final String CONTENU_ACTIF = "finance.piece-jointe.contenu-actif";
    public static final int TAILLE_MAXIMALE = 5 * 1024 * 1024;

    private static final List<String> NOMS_ACTIFS = List.of("/JAVASCRIPT", "/JS", "/LAUNCH", "/EMBEDDEDFILE", "/RICHMEDIA");
    private static final Pattern ECHAPPEMENT = Pattern.compile("#([0-9A-Fa-f]{2})");

    private ContenuPieceJointe() {
    }

    /** @throws ValidationEchouee sur le champ {@code fichier} si le fichier est vide, trop gros, d'un format non admis ou actif */
    public static FormatPieceJointe admettre(byte[] octets) {
        if (octets.length == 0 || octets.length > TAILLE_MAXIMALE) {
            throw ValidationEchouee.surLeChamp(CHAMP, TAILLE_INVALIDE);
        }
        FormatPieceJointe format = FormatPieceJointe.detecter(octets)
                .orElseThrow(() -> ValidationEchouee.surLeChamp(CHAMP, FORMAT_INVALIDE));
        if (format == FormatPieceJointe.PDF && estActif(octets)) {
            throw ValidationEchouee.surLeChamp(CHAMP, CONTENU_ACTIF);
        }
        return format;
    }

    /** Empreinte SHA-256 en hexadécimal minuscule (64 caractères). */
    public static String empreinte(byte[] octets) {
        return empreinte("SHA-256", octets);
    }

    /** Empreinte selon l'algorithme désigné ; un algorithme que la plateforme ne fournit pas est une erreur de configuration. */
    static String empreinte(String algorithme, byte[] octets) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(algorithme).digest(octets));
        } catch (NoSuchAlgorithmException absent) {
            throw new IllegalStateException(absent);
        }
    }

    private static boolean estActif(byte[] octets) {
        String texte = desechapper(new String(octets, StandardCharsets.ISO_8859_1)).toUpperCase(Locale.ROOT);
        return NOMS_ACTIFS.stream().anyMatch(texte::contains);
    }

    private static String desechapper(String texte) {
        Matcher echappe = ECHAPPEMENT.matcher(texte);
        StringBuilder clair = new StringBuilder(texte.length());
        while (echappe.find()) {
            echappe.appendReplacement(clair, Matcher.quoteReplacement(String.valueOf((char) Integer.parseInt(echappe.group(1), 16))));
        }
        return echappe.appendTail(clair).toString();
    }
}
