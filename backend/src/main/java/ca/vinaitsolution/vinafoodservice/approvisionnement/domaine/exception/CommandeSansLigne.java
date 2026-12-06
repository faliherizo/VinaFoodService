package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Aucun besoin net de la période n'a d'offre chez ce fournisseur : aucune commande n'est préparée (422). */
public class CommandeSansLigne extends RegleMetierViolee {

    public static final String CODE = "approvisionnement.commande.aucune-ligne";

    public CommandeSansLigne() {
        super(CODE);
    }
}
