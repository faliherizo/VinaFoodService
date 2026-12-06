package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

import java.util.Objects;

/** Menus d'un cycle tels que les contrôles et le coût prévisionnel les lisent (ADR 0003 : sans charger l'agrégat), et son site. */
public record MenusDuCycleVue(SiteId site, MenusCycle menus) {

    public MenusDuCycleVue {
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(menus, "menus");
    }
}
