package ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Aucune valeur de ce catalogue ne porte cet identifiant. */
public class ValeurCatalogueIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "referentiel.valeur.introuvable";

    public ValeurCatalogueIntrouvable() {
        super(CODE);
    }
}
