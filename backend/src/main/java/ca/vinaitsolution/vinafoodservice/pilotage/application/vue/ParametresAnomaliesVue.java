package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAnomalie;

import java.util.List;

/** Paramètres de la détection d'anomalies du tenant (EF-63) : réglage de chaque type, dans l'ordre du catalogue, et version. */
public record ParametresAnomaliesVue(List<ReglageAnomalie> reglages, long version) {

    public ParametresAnomaliesVue {
        reglages = List.copyOf(reglages);
    }
}
