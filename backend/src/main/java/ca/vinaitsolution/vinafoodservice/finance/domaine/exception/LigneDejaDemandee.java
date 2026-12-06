package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Une ligne de la facture figure déjà dans une demande qui n'a pas été refusée : 409 (un écart, une seule demande en cours). */
public class LigneDejaDemandee extends ConflitMetier {

    public static final String CODE = "finance.demande.ligne-deja-demandee";

    public LigneDejaDemandee() {
        super(CODE);
    }
}
