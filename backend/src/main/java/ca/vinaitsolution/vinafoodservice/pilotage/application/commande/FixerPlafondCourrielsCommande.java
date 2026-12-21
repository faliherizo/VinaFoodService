package ca.vinaitsolution.vinafoodservice.pilotage.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Plafond quotidien des courriels d'avis par personne, fixé par le tenant (VF-59) ; nul s'il est absent du corps. */
public record FixerPlafondCourrielsCommande(LocataireId locataire, Integer plafondQuotidien, Acteur auteur) {

    public FixerPlafondCourrielsCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(auteur, "auteur");
    }
}
