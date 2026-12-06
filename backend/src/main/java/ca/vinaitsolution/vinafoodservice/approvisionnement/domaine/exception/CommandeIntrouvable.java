package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Commande absente, d'un autre tenant, d'un site hors de la portée de l'utilisateur ou d'un autre fournisseur : 404, sans distinction. */
public class CommandeIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "approvisionnement.commande.introuvable";

    public CommandeIntrouvable() {
        super(CODE);
    }
}
