package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

/**
 * Largeur et hauteur d'une image, en pixels. Une image admise a au plus 10 000 px de côté et 40 millions de pixels : ces bornes se
 * vérifient sur l'en-tête, avant tout décodage, pour qu'une « bombe » de décompression ne soit jamais décodée (ADR 0117).
 */
public record DimensionsImage(int largeur, int hauteur) {

    public static final String CHAMP = "photo";
    public static final String INVALIDES = "recette.photo.dimensions-invalides";
    static final int COTE_MAXIMAL = 10_000;
    static final long PIXELS_MAXIMAUX = 40_000_000L;

    public DimensionsImage {
        if (largeur < 1 || hauteur < 1) {
            throw new IllegalArgumentException("une image a au moins un pixel de côté");
        }
    }

    public boolean estAdmissible() {
        return largeur <= COTE_MAXIMAL && hauteur <= COTE_MAXIMAL && (long) largeur * hauteur <= PIXELS_MAXIMAUX;
    }

    /**
     * Dimensions ramenées pour que le plus grand côté ne dépasse pas {@code coteMaximal}, proportions gardées (arrondi au pixel le
     * plus proche, jamais sous 1 px) ; inchangées si l'image tient déjà.
     */
    public DimensionsImage reduites(int coteMaximal) {
        int plusGrand = Math.max(largeur, hauteur);
        if (plusGrand <= coteMaximal) {
            return this;
        }
        double facteur = (double) coteMaximal / plusGrand;
        return new DimensionsImage(Math.max(1, (int) Math.round(largeur * facteur)), Math.max(1, (int) Math.round(hauteur * facteur)));
    }

    /** Dimensions d'une image tournée d'un quart de tour : largeur et hauteur échangées. */
    public DimensionsImage tournees() {
        return new DimensionsImage(hauteur, largeur);
    }
}
