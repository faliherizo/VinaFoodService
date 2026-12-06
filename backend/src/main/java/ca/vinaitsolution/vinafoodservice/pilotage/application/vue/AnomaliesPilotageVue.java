package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Page d'anomalies (EF-63, maquette 24), premier jour examiné, nombre d'anomalies encore à examiner (onglet « Anomalies (n) »), sites
 * où l'utilisateur en lit, codes des détecteurs indisponibles.
 */
public record AnomaliesPilotageVue(Page<AnomalieVue> page, LocalDate depuis, long aExaminer, List<SitePilotageVue> sites,
                                   Set<String> indisponibles) {

    public AnomaliesPilotageVue {
        Objects.requireNonNull(page, "page");
        Objects.requireNonNull(depuis, "depuis");
        sites = List.copyOf(sites);
        indisponibles = Set.copyOf(indisponibles);
    }
}
