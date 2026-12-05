package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Celui qui a soumis un cycle ne l'approuve ni ne le retourne (séparation des tâches, ADR 0120) : 409. */
public class ValidationParLAuteur extends ConflitMetier {

    public static final String CODE = "menu.cycle.validation-par-l-auteur";

    public ValidationParLAuteur() {
        super(CODE);
    }
}
