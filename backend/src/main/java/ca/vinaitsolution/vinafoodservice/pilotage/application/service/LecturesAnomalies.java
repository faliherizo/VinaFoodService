package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SitesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.TraitementsAnomaliesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAnomaliesRepository;

import java.util.Objects;

/** Lectures du calcul des anomalies : sites du tenant, paramètres de la détection, traitements, libellés des données saisies. */
public record LecturesAnomalies(SitesPilotage sites, ParametresAnomaliesRepository parametres, TraitementsAnomaliesLecture traitements,
                                ObjetsSaisis objets) {

    public LecturesAnomalies {
        Objects.requireNonNull(sites, "sites");
        Objects.requireNonNull(parametres, "parametres");
        Objects.requireNonNull(traitements, "traitements");
        Objects.requireNonNull(objets, "objets");
    }
}
