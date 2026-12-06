package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Une commande n'a qu'une réception ; elle est déjà commencée (on la reprend) : 409. */
public class ReceptionDejaCommencee extends ConflitMetier {

    public static final String CODE = "approvisionnement.reception.deja-commencee";

    public ReceptionDejaCommencee() {
        super(CODE);
    }
}
