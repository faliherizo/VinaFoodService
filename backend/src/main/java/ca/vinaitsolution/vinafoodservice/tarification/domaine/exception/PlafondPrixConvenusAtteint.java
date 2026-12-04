package ca.vinaitsolution.vinafoodservice.tarification.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Le contrat a déjà son nombre maximal de prix convenus : 409. */
public class PlafondPrixConvenusAtteint extends ConflitMetier {

    public static final String CODE = "tarification.contrat.plafond-atteint";

    public PlafondPrixConvenusAtteint() {
        super(CODE);
    }
}
