package ca.vinaitsolution.vinafoodservice.tarification.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Numéro de contrat déjà employé dans le tenant : 409. */
public class NumeroContratDejaUtilise extends ConflitMetier {

    public static final String CODE = "tarification.contrat.numero-deja-utilise";

    public NumeroContratDejaUtilise() {
        super(CODE);
    }
}
