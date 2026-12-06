package ca.vinaitsolution.vinafoodservice.prevision.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Lecture des paramètres des quantités recommandées du tenant (VF-18). */
public record LireParametresQuantitesRequete(LocataireId locataire) {

    public LireParametresQuantitesRequete {
        Objects.requireNonNull(locataire, "locataire");
    }
}
