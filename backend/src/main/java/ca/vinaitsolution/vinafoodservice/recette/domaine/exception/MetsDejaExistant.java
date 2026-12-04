package ca.vinaitsolution.vinafoodservice.recette.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Une autre recette du tenant porte déjà ce mets (EF-01) : 409. */
public class MetsDejaExistant extends ConflitMetier {

    public static final String CODE = "recette.mets.deja-existant";

    public MetsDejaExistant() {
        super(CODE);
    }
}
