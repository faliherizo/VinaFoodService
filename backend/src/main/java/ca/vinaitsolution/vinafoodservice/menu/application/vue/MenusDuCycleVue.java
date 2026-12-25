package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ReglesFigees;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Menus d'un cycle tels que les contrôles et le coût prévisionnel les lisent (ADR 0003 : sans charger l'agrégat), son site, son
 * premier jour (la popularité date chaque jour du cycle, VF-17) et les règles figées à son approbation (VF-90 ; aucune avant).
 */
public record MenusDuCycleVue(SiteId site, MenusCycle menus, LocalDate debut, Optional<ReglesFigees> reglesFigees) {

    public MenusDuCycleVue {
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(reglesFigees, "reglesFigees");
    }

    /** Menus d'un cycle sans règle figée (brouillon, en validation, retourné, ou approuvé avant VF-90). */
    public MenusDuCycleVue(SiteId site, MenusCycle menus, LocalDate debut) {
        this(site, menus, debut, Optional.empty());
    }
}
