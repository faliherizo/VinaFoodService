package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutPrevisionnel;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;

/** Coût prévisionnel d'un cycle (EF-11) à la date des prix : la règle publiée, les menus, le coût de chaque mets et les totaux. */
public record CoutPrevisionnelVue(LocalDate date, String regle, MenusCycle menus, Map<RecetteId, CoutMets> couts, CoutPrevisionnel cout) {

    public CoutPrevisionnelVue {
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(regle, "regle");
        Objects.requireNonNull(menus, "menus");
        couts = Map.copyOf(couts);
        Objects.requireNonNull(cout, "cout");
    }
}
