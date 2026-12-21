package ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Avis par courriel demandés sans adresse nominative connue du compte de la personne (VF-59) : 422. */
public class AdresseCourrielInconnue extends RegleMetierViolee {

    public static final String CODE = "pilotage.avis.courriel.adresse-inconnue";

    public AdresseCourrielInconnue() {
        super(CODE);
    }
}
