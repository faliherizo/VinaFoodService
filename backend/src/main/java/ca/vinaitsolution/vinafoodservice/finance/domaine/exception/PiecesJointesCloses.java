package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Une demande refusée ou réglée ne reçoit plus de pièce jointe : 409. */
public class PiecesJointesCloses extends ConflitMetier {

    public static final String CODE = "finance.demande.pieces-jointes-closes";

    public PiecesJointesCloses() {
        super(CODE);
    }
}
