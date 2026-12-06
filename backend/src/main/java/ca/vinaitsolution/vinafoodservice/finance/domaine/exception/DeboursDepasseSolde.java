package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Un débours ne dépasse jamais le solde à payer de la facture (montant facturé moins les débours déjà saisis) : 409. */
public class DeboursDepasseSolde extends ConflitMetier {

    public static final String CODE = "finance.debours.depasse-le-solde";

    public DeboursDepasseSolde() {
        super(CODE);
    }
}
