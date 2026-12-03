package ca.vinaitsolution.vinafoodservice.incident.domaine.valeur;

/** Bornes communes des textes de rubrique et de rapport : non vides, au plus {@value #MAXIMUM} caractères. */
public final class TexteRubrique {

    public static final int MAXIMUM = 4000;

    private TexteRubrique() {
    }

    public static boolean estValide(String texte) {
        return texte != null && !texte.isBlank() && texte.strip().length() <= MAXIMUM;
    }
}
