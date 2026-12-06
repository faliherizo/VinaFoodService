package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Commande soumise ou envoyée : ses lignes ne se modifient plus (un bon envoyé est figé) : 409. */
public class CommandeNonModifiable extends ConflitMetier {

    public static final String CODE = "approvisionnement.commande.non-modifiable";

    public CommandeNonModifiable() {
        super(CODE);
    }
}
