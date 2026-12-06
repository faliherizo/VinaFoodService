package ca.vinaitsolution.vinafoodservice.prevision.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Lecture des paramètres de la popularité du tenant (VF-17). */
public record LireParametresPopulariteRequete(LocataireId locataire) {

    public LireParametresPopulariteRequete {
        Objects.requireNonNull(locataire, "locataire");
    }
}
