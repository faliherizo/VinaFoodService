package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Commande dont toutes les quantités commandées sont nulles : elle ne se soumet pas : 409. */
public class CommandeVide extends ConflitMetier {

    public static final String CODE = "approvisionnement.commande.vide";

    public CommandeVide() {
        super(CODE);
    }
}
