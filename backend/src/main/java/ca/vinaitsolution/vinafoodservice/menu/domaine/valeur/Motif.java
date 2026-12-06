package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Optional;

/** Motif d'une modification de repas (EF-27), facultatif : 1 à {@value #LONGUEUR_MAXIMALE} caractères. */
public record Motif(String valeur) {

    static final int LONGUEUR_MAXIMALE = 500;
    static final String INVALIDE = "menu.repas.motif-invalide";

    public Motif {
        if (valeur == null || valeur.isBlank() || valeur.length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("motif", INVALIDE);
        }
        valeur = valeur.strip();
    }

    /** Un texte absent ou blanc n'est pas un motif ; sinon il en est un, valide ou refusé. */
    public static Optional<Motif> facultatif(Optional<String> texte) {
        return texte.filter(saisi -> !saisi.isBlank()).map(Motif::new);
    }
}
