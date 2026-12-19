package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** La demande porte déjà le nombre maximal de pièces jointes : 409. */
public class PlafondPiecesJointes extends ConflitMetier {

    public static final String CODE = "finance.demande.plafond-pieces-jointes";

    public PlafondPiecesJointes() {
        super(CODE);
    }
}
