package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Export CSV des anomalies lisibles, avec les filtres de la liste, dans une langue (VF-83, EF-63). */
public record ExporterAnomaliesRequete(LocataireId locataire, AnomaliesRequete.Filtres filtres, String langue) {

    public ExporterAnomaliesRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(filtres, "filtres");
        Objects.requireNonNull(langue, "langue");
    }
}
