package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;

/** Règles et familles des mets valent pour tous les sites : seule une permission sur tout le tenant les modifie (403). */
public class ParametrageHorsPortee extends AccesInterdit {

    public static final String CODE = "menu.configuration.hors-portee";

    public ParametrageHorsPortee() {
        super(CODE);
    }
}
