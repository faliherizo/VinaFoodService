package ca.vinaitsolution.vinafoodservice.recette.application.port;

import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.FormatImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ImageNormalisee;

/** Normalisation d'une image déposée (ADR 0117) : dimensions bornées avant décodage, orientation, réduction, réencodage. */
public interface TraitementImage {

    /** Plus grand côté d'une image stockée. */
    int COTE_MAXIMAL = 2048;
    String ILLISIBLE = "recette.photo.illisible";

    /**
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee sur le champ {@code photo} si les
     *         dimensions dépassent les bornes ({@code recette.photo.dimensions-invalides}) ou si l'image ne se décode pas
     *         ({@value #ILLISIBLE})
     */
    ImageNormalisee normaliser(byte[] octets, FormatImage format);
}
