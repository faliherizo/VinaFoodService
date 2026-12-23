package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomaliesFiltreesVue;

/** Mise en forme des anomalies filtrées (VF-83) : CSV du socle, en-têtes et libellés dans la langue demandée (fr-CA ou en-CA). */
public interface RenduAnomalies {

    byte[] csv(AnomaliesFiltreesVue anomalies, String langue);
}
