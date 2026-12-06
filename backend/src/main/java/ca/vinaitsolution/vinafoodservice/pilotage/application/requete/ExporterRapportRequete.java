package ca.vinaitsolution.vinafoodservice.pilotage.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Export d'un rapport entier (toutes ses lignes) en CSV ou en PDF, dans une langue (VF-24). */
public record ExporterRapportRequete(LocataireId locataire, ParametresRapportRequete parametres, Format format, String langue) {

    /** Formats d'export. */
    public enum Format {
        CSV,
        PDF
    }

    public ExporterRapportRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(parametres, "parametres");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(langue, "langue");
    }
}
