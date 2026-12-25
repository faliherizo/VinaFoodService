package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;

import java.util.Map;
import java.util.Objects;

/** Page de l'historique d'un cycle (EF-27) et le nom affiché de ses auteurs (sujet → nom ; absent : plus de compte, VF-90). */
public record HistoriqueCycleVue(Page<ModificationMenuVue> page, Map<String, String> noms) {

    public HistoriqueCycleVue {
        Objects.requireNonNull(page, "page");
        noms = Map.copyOf(noms);
    }
}
