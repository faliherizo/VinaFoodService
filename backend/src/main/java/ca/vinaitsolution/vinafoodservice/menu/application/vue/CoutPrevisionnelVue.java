package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutPrevisionnel;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MetsServi;

import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Coût prévisionnel d'un cycle (EF-11) à la date des prix : la stratégie retenue par le tenant et celle appliquée, les menus, le coût
 * de chaque mets servi (prévu ou en variante, VF-89), les variantes que la version active ne prévoit plus, et les totaux.
 */
public record CoutPrevisionnelVue(LocalDate date, Strategie strategie, MenusCycle menus, Chiffres chiffres, CoutPrevisionnel cout) {

    /** Stratégie du coût par convive retenue par le tenant et celle appliquée (les parts égales si la retenue n'est plus offerte). */
    public record Strategie(String retenue, String appliquee) {

        public Strategie {
            Objects.requireNonNull(retenue, "retenue");
            Objects.requireNonNull(appliquee, "appliquee");
        }
    }

    /** Coût de chaque mets servi chiffré, et mets servis dont la variante ne s'applique plus à la version active. */
    public record Chiffres(Map<MetsServi, CoutMets> couts, Set<MetsServi> variantesNonPrevues) {

        public Chiffres {
            couts = Map.copyOf(couts);
            variantesNonPrevues = Set.copyOf(variantesNonPrevues);
        }
    }

    public CoutPrevisionnelVue {
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(strategie, "strategie");
        Objects.requireNonNull(menus, "menus");
        Objects.requireNonNull(chiffres, "chiffres");
        Objects.requireNonNull(cout, "cout");
    }
}
