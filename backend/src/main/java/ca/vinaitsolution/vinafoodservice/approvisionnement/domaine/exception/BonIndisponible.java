package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** Le bon de commande n'existe qu'une fois la commande validée et envoyée : 409. */
public class BonIndisponible extends ConflitMetier {

    public static final String CODE = "approvisionnement.commande.bon-indisponible";

    public BonIndisponible() {
        super(CODE);
    }
}
