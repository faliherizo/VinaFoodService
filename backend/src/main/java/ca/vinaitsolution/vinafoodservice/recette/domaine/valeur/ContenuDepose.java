package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/**
 * Règle d'admission du fichier déposé pour une photographie (ADR 0117) : de 1 octet à 5 Mio, puis JPEG ou PNG reconnu par ses
 * octets. La taille se juge avant le format : un fichier trop gros n'est pas examiné.
 */
public final class ContenuDepose {

    public static final String CHAMP = "photo";
    public static final String TAILLE_INVALIDE = "recette.photo.taille-invalide";
    public static final String FORMAT_INVALIDE = "recette.photo.format-invalide";
    public static final int TAILLE_MAXIMALE = 5 * 1024 * 1024;

    private ContenuDepose() {
    }

    /** @throws ValidationEchouee sur le champ {@code photo} si le fichier est vide, trop gros ou d'un format non admis */
    public static FormatImage admettre(byte[] octets) {
        if (octets.length == 0 || octets.length > TAILLE_MAXIMALE) {
            throw ValidationEchouee.surLeChamp(CHAMP, TAILLE_INVALIDE);
        }
        return FormatImage.detecter(octets).orElseThrow(() -> ValidationEchouee.surLeChamp(CHAMP, FORMAT_INVALIDE));
    }
}
