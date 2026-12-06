package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Paramètres de la détection d'anomalies du tenant (EF-63). */
public record LireParametresAnomaliesRequete(LocataireId locataire) {

    public LireParametresAnomaliesRequete {
        Objects.requireNonNull(locataire, "locataire");
    }
}
