package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Une facture de ce numéro est déjà saisie pour ce fournisseur : 409 (une facture ne se saisit qu'une fois). */
public class NumeroFactureDejaSaisi extends ConflitMetier {

    public static final String CODE = "finance.facture.numero-deja-saisi";

    public NumeroFactureDejaSaisi() {
        super(CODE);
    }
}
