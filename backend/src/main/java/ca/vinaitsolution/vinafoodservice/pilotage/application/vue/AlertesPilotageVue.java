package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/** Page d'alertes (EF-47), sites où l'utilisateur en lit, et codes des sources indisponibles. */
public record AlertesPilotageVue(Page<AlerteVue> page, List<SitePilotageVue> sites, Set<String> indisponibles) {

    public AlertesPilotageVue {
        Objects.requireNonNull(page, "page");
        sites = List.copyOf(sites);
        indisponibles = Set.copyOf(indisponibles);
    }
}
