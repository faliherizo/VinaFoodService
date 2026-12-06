package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomalieVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;

import java.util.List;
import java.util.Set;

/**
 * Anomalies détectées pour un utilisateur (EF-63) : triées de la plus grave à la moins grave, puis de la plus récente à la plus
 * ancienne ; sites où au moins un détecteur lui est lisible ; codes des détecteurs en échec (leurs anomalies manquent).
 */
public record ResultatAnomalies(List<AnomalieVue> anomalies, List<SitePilotageVue> sites, Set<String> indisponibles) {

    public ResultatAnomalies {
        anomalies = List.copyOf(anomalies);
        sites = List.copyOf(sites);
        indisponibles = Set.copyOf(indisponibles);
    }
}
