package ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Aucun catalogue de ce tenant ne porte cet identifiant. */
public class CatalogueIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "referentiel.catalogue.introuvable";

    public CatalogueIntrouvable() {
        super(CODE);
    }
}
