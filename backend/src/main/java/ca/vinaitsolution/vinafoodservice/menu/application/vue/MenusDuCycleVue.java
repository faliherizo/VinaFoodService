package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Objects;

/** Menus d'un cycle tels que les contrôles et le coût prévisionnel les lisent (ADR 0003 : sans charger l'agrégat), son site et son premier jour (la popularité date chaque jour du cycle, VF-17). */
public record MenusDuCycleVue(SiteId site, MenusCycle menus, LocalDate debut) {

    public MenusDuCycleVue {
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(debut, "debut");
    }
}
