package ca.vinaitsolution.vinafoodservice.locataire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** La destruction s'approuve par une autre personne que le demandeur (séparation des tâches). */
public class ApprobationParLeDemandeur extends RegleMetierViolee {

    public static final String CODE = "locataire.destruction-meme-personne";

    public ApprobationParLeDemandeur() {
        super(CODE);
    }
}
