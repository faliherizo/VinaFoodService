package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Set;
import java.util.zip.CRC32;

/**
 * Règle d'admission d'une photo de non-conformité (VF-91 ; ADR 0117, 0169, 0203) : de 1 octet à 5 Mio, puis JPEG ou PNG reconnu par ses
 * octets, puis structure lue de bout en bout. Les métadonnées qui peuvent porter un renseignement personnel (position, appareil,
 * auteur, commentaires) sont retirées sans décoder l'image : en JPEG, les segments APP1 à APP13, APP15 et COM avant le début de
 * l'image, et ce qui suit sa fin ; en PNG, les morceaux {@code eXIf}, {@code tEXt}, {@code zTXt}, {@code iTXt} et {@code tIME}, et ce
 * qui suit {@code IEND}. La taille se juge avant le format, le format avant la structure.
 */
public final class ContenuPhoto {

    public static final String CHAMP = "photo";
    public static final String TAILLE_INVALIDE = "approvisionnement.reception.photo-taille-invalide";
    public static final String FORMAT_INVALIDE = "approvisionnement.reception.photo-format-invalide";
    public static final String ILLISIBLE = "approvisionnement.reception.photo-illisible";
    public static final int TAILLE_MAXIMALE = 5 * 1024 * 1024;

    private static final int MARQUEUR = 0xFF;
    private static final int DEBUT_IMAGE = 0xDA;
    private static final int FIN_IMAGE = 0xD9;
    private static final int APP1 = 0xE1;
    private static final int APP13 = 0xED;
    private static final int APP15 = 0xEF;
    private static final int COMMENTAIRE = 0xFE;
    private static final int RST0 = 0xD0;
    private static final int RST7 = 0xD7;
    private static final int TEM = 0x01;
    private static final Set<String> MORCEAUX_RETIRES = Set.of("eXIf", "tEXt", "zTXt", "iTXt", "tIME");
    private static final int ENTETE_MORCEAU = 8;
    private static final int CONTROLE = 4;

    private ContenuPhoto() {
    }

    /** @throws ValidationEchouee sur le champ {@code photo} si la photo est vide, trop grosse, d'un format non admis ou illisible */
    public static PhotoAdmise admettre(byte[] octets) {
        if (octets.length == 0 || octets.length > TAILLE_MAXIMALE) {
            throw ValidationEchouee.surLeChamp(CHAMP, TAILLE_INVALIDE);
        }
        FormatPhoto format = FormatPhoto.detecter(octets).orElseThrow(() -> ValidationEchouee.surLeChamp(CHAMP, FORMAT_INVALIDE));
        byte[] nettoyes = format == FormatPhoto.JPEG ? jpeg(octets) : png(octets);
        return new PhotoAdmise(format, nettoyes, empreinte("SHA-256", nettoyes));
    }

    /** Empreinte selon l'algorithme désigné ; un algorithme que la plateforme ne fournit pas est une erreur de configuration. */
    static String empreinte(String algorithme, byte[] octets) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance(algorithme).digest(octets));
        } catch (NoSuchAlgorithmException absent) {
            throw new IllegalStateException(absent);
        }
    }

    private static byte[] jpeg(byte[] octets) {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream(octets.length);
        sortie.write(octets, 0, 2);
        int position = 2;
        while (true) {
            exiger(position + 1 < octets.length && (octets[position] & MARQUEUR) == MARQUEUR);
            int marqueur = octets[position + 1] & MARQUEUR;
            if (marqueur == MARQUEUR) {
                position++;
                continue;
            }
            exiger(marqueur != FIN_IMAGE);
            if (marqueur == TEM || marqueur >= RST0 && marqueur <= RST7) {
                sortie.write(octets, position, 2);
                position += 2;
                continue;
            }
            exiger(position + 3 < octets.length);
            int longueur = ((octets[position + 2] & MARQUEUR) << 8) | (octets[position + 3] & MARQUEUR);
            int fin = position + 2 + longueur;
            exiger(longueur >= 2 && fin <= octets.length);
            if (marqueur == DEBUT_IMAGE) {
                int finImage = derniereFin(octets, fin);
                sortie.write(octets, position, finImage - position);
                return sortie.toByteArray();
            }
            if (!estMetadonnee(marqueur)) {
                sortie.write(octets, position, fin - position);
            }
            position = fin;
        }
    }

    private static boolean estMetadonnee(int marqueur) {
        return marqueur >= APP1 && marqueur <= APP13 || marqueur == APP15 || marqueur == COMMENTAIRE;
    }

    /** Position qui suit la dernière fin d'image ({@code FF D9}) après le début des données ; illisible s'il n'y en a pas. */
    private static int derniereFin(byte[] octets, int depuis) {
        for (int position = octets.length - 2; position >= depuis; position--) {
            if ((octets[position] & MARQUEUR) == MARQUEUR && (octets[position + 1] & MARQUEUR) == FIN_IMAGE) {
                return position + 2;
            }
        }
        throw illisible();
    }

    private static byte[] png(byte[] octets) {
        ByteArrayOutputStream sortie = new ByteArrayOutputStream(octets.length);
        int signature = FormatPhoto.PNG.longueurSignature();
        sortie.write(octets, 0, signature);
        int position = signature;
        boolean premier = true;
        boolean donnees = false;
        while (true) {
            exiger(position + ENTETE_MORCEAU <= octets.length);
            long longueur = ((long) (octets[position] & MARQUEUR) << 24) | ((octets[position + 1] & MARQUEUR) << 16)
                    | ((octets[position + 2] & MARQUEUR) << 8) | (octets[position + 3] & MARQUEUR);
            exiger(longueur <= octets.length - position - ENTETE_MORCEAU - CONTROLE);
            int fin = position + ENTETE_MORCEAU + (int) longueur + CONTROLE;
            String type = new String(octets, position + 4, 4, StandardCharsets.ISO_8859_1);
            exiger(controleExact(octets, position, (int) longueur));
            exiger(!premier || "IHDR".equals(type));
            premier = false;
            donnees |= "IDAT".equals(type);
            if (!MORCEAUX_RETIRES.contains(type)) {
                sortie.write(octets, position, fin - position);
            }
            if ("IEND".equals(type)) {
                exiger(donnees);
                return sortie.toByteArray();
            }
            position = fin;
        }
    }

    private static boolean controleExact(byte[] octets, int position, int longueur) {
        CRC32 calcul = new CRC32();
        calcul.update(octets, position + 4, 4 + longueur);
        int debut = position + ENTETE_MORCEAU + longueur;
        long lu = ((long) (octets[debut] & MARQUEUR) << 24) | ((octets[debut + 1] & MARQUEUR) << 16)
                | ((octets[debut + 2] & MARQUEUR) << 8) | (octets[debut + 3] & MARQUEUR);
        return calcul.getValue() == lu;
    }

    private static void exiger(boolean condition) {
        if (!condition) {
            throw illisible();
        }
    }

    private static ValidationEchouee illisible() {
        return ValidationEchouee.surLeChamp(CHAMP, ILLISIBLE);
    }
}
