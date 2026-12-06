package ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.AccesInterdit;

/** Les paramètres valent pour tous les sites : seule une permission de configuration sur tout le tenant les remplace (403). */
public class ParametresHorsPortee extends AccesInterdit {

    public static final String CODE = "inventaire.parametres.hors-portee";

    public ParametresHorsPortee() {
        super(CODE);
    }
}
