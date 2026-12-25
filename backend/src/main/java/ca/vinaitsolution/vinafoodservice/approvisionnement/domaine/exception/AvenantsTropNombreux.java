package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** La commande a déjà son dernier avenant permis : 409. */
public class AvenantsTropNombreux extends ConflitMetier {

    public static final String CODE = "approvisionnement.avenant.trop-nombreux";

    public AvenantsTropNombreux() {
        super(CODE);
    }
}
