package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Une réception attestée est figée : aucun constat ne s'y ajoute et elle ne s'atteste qu'une fois : 409. */
public class ReceptionAttesteeFigee extends ConflitMetier {

    public static final String CODE = "approvisionnement.reception.attestee";

    public ReceptionAttesteeFigee() {
        super(CODE);
    }
}
