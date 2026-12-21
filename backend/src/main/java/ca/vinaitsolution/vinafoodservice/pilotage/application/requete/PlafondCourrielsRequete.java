package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Plafond quotidien des courriels d'avis du tenant (VF-59). */
public record PlafondCourrielsRequete(LocataireId locataire) {

    public PlafondCourrielsRequete {
        Objects.requireNonNull(locataire, "locataire");
    }
}
