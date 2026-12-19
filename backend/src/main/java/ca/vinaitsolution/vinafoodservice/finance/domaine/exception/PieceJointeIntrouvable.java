package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Pièce jointe absente, d'une autre demande ou d'un autre tenant, ou binaire manquant : 404. */
public class PieceJointeIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "finance.piece-jointe.introuvable";

    public PieceJointeIntrouvable() {
        super(CODE);
    }
}
