package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.service;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FormatPhoto;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoAdmise;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Admission d'une photo de non-conformité (VF-91 ; ADR 0117, 0169, 0203) : de 1 octet à 5 Mio, puis JPEG ou PNG reconnu par ses
 * octets, puis structure lue de bout en bout, dimensions bornées. Seuls les segments ou morceaux nécessaires à l'image sont gardés
 * (liste blanche) : tout ce qui peut porter un renseignement personnel (position, appareil, auteur, commentaires, vignettes, images
 * secondaires) est retiré sans décoder l'image, comme ce qui suit sa première fin. La taille se juge avant le format, le format
 * avant la structure.
 */
public final class AdmissionPhoto {

    public static final String CHAMP = "photo";
    public static final String TAILLE_INVALIDE = "approvisionnement.reception.photo-taille-invalide";
    public static final String FORMAT_INVALIDE = "approvisionnement.reception.photo-format-invalide";
    public static final String ILLISIBLE = "approvisionnement.reception.photo-illisible";
    public static final String DIMENSIONS_INVALIDES = "approvisionnement.reception.photo-dimensions-invalides";
    public static final int TAILLE_MAXIMALE = 5 * 1024 * 1024;
    /** Côté le plus long admis, en pixels. */
    public static final int COTE_MAXIMAL = 12_000;
    /** Surface la plus grande admise, en pixels : une « bombe de pixels » ne s'ouvre pas chez la personne qui consulte. */
    public static final long SURFACE_MAXIMALE = 50_000_000L;

    private AdmissionPhoto() {
    }

    /**
     * @throws ValidationEchouee sur le champ {@code photo} si la photo est vide, trop grosse, d'un format non admis, illisible ou de
     *                           dimensions démesurées
     */
    public static PhotoAdmise admettre(byte[] octets) {
        if (octets.length == 0 || octets.length > TAILLE_MAXIMALE) {
            throw ValidationEchouee.surLeChamp(CHAMP, TAILLE_INVALIDE);
        }
        FormatPhoto format = FormatPhoto.detecter(octets).orElseThrow(() -> ValidationEchouee.surLeChamp(CHAMP, FORMAT_INVALIDE));
        byte[] nettoyes = format == FormatPhoto.JPEG ? new NettoyageJpeg(octets).nettoyer() : new NettoyagePng(octets).nettoyer();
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

    /** Dimensions lues dans l'en-tête de l'image : chaque côté de 1 à {@value #COTE_MAXIMAL}, surface au plus {@value #SURFACE_MAXIMALE}. */
    static void exigerDimensions(long largeur, long hauteur) {
        if (largeur < 1 || hauteur < 1 || largeur > COTE_MAXIMAL || hauteur > COTE_MAXIMAL || largeur * hauteur > SURFACE_MAXIMALE) {
            throw ValidationEchouee.surLeChamp(CHAMP, DIMENSIONS_INVALIDES);
        }
    }

    static void exiger(boolean condition) {
        if (!condition) {
            throw illisible();
        }
    }

    static ValidationEchouee illisible() {
        return ValidationEchouee.surLeChamp(CHAMP, ILLISIBLE);
    }

    /** Entier non signé gros-boutiste de {@code longueur} octets. */
    static long entier(byte[] octets, int position, int longueur) {
        long valeur = 0;
        for (int rang = 0; rang < longueur; rang++) {
            valeur = (valeur << 8) | (octets[position + rang] & 0xFF);
        }
        return valeur;
    }
}
