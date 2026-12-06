package ca.vinaitsolution.vinafoodservice.finance.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Commande inconnue, non envoyée, d'un autre tenant ou dont le site est hors de la portée de la saisie : 404, sans distinction. */
public class CommandeIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "finance.commande.introuvable";

    public CommandeIntrouvable() {
        super(CODE);
    }
}
