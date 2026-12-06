package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;

import java.util.List;
import java.util.Set;

/**
 * Alertes calculées pour un utilisateur (EF-47) : triées de la plus grave à la moins grave, puis par échéance ; sites où au moins un
 * type d'alerte lui est lisible ; codes des sources en échec (leurs alertes manquent, les autres sont servies).
 */
public record ResultatAlertes(List<AlerteVue> alertes, List<SitePilotageVue> sites, Set<String> indisponibles) {

    public ResultatAlertes {
        alertes = List.copyOf(alertes);
        sites = List.copyOf(sites);
        indisponibles = Set.copyOf(indisponibles);
    }
}
