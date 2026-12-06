package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Celui qui a soumis une commande ne la valide ni ne la retourne (séparation des tâches, ADR 0122) : 409. */
public class ValidationParLAuteur extends ConflitMetier {

    public static final String CODE = "approvisionnement.commande.validation-par-l-auteur";

    public ValidationParLAuteur() {
        super(CODE);
    }
}
