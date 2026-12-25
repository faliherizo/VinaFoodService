package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Une nouvelle version de ce cycle approuvé existe déjà : il n'en a qu'une (409, VF-90 ; ADR 0205). */
public class NouvelleVersionExistante extends ConflitMetier {

    public static final String CODE = "menu.cycle.nouvelle-version-existante";

    public NouvelleVersionExistante() {
        super(CODE);
    }
}
