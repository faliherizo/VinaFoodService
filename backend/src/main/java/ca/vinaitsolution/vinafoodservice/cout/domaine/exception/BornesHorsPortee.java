package ca.vinaitsolution.vinafoodservice.cout.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;

/** Les bornes valent pour tous les sites : seule une permission d'écriture sur tout le tenant les remplace (403). */
public class BornesHorsPortee extends AccesInterdit {

    public static final String CODE = "cout.bornes.hors-portee";

    public BornesHorsPortee() {
        super(CODE);
    }
}
