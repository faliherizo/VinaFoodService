package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Au-delà du seuil de double contrôle, qui a préparé une demande ne l'émet pas (séparation des tâches, ADR 0147) : 409. */
public class EmissionParLAuteur extends ConflitMetier {

    public static final String CODE = "finance.demande.emission-par-l-auteur";

    public EmissionParLAuteur() {
        super(CODE);
    }
}
