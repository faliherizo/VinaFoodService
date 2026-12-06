package ca.vinaitsolution.vinafoodservice.synchronisation.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Saisie plus ancienne que la durée de vie hors ligne du tenant : elle n'est pas rejouée (ADR 0102). */
public class OperationExpiree extends RegleMetierViolee {

    public static final String CODE = "synchronisation.operation.expiree";

    public OperationExpiree() {
        super(CODE);
    }
}
