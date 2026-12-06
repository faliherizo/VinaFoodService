package ca.vinaitsolution.vinafoodservice.menu.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.PopularitesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PopulariteRepasVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PopulariteRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PopularitesCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Popularité prévue des repas composés d'un cycle (VF-17, EF-24) : chaque repas qui offre au moins un mets typé est estimé par la
 * prévision à la prochaine date où il sera servi, à partir de la date demandée ; ses types offerts sont ceux de ses mets.
 */
public record PopularitesDuCycle(PopularitesMenu popularites) {

    public PopularitesDuCycle {
        Objects.requireNonNull(popularites, "popularites");
    }

    /** Popularités lues des repas composés du cycle ; un repas sans mets typé n'est pas demandé. */
    public List<PopulariteRepasVue> lire(LocataireId locataire, MenusDuCycleVue cycle, LocalDate date, Map<RecetteId, TypePlatId> types) {
        List<PopularitesMenu.RepasAEstimer> demandes = cycle.menus().repas().entrySet().stream()
                .map(repas -> new PopularitesMenu.RepasAEstimer(repas.getKey(),
                        cycle.menus().duree().prochaineDate(cycle.debut(), repas.getKey().jour(), date), typesOfferts(repas.getValue(), types)))
                .filter(demande -> !demande.typesPlat().isEmpty()).toList();
        return popularites.popularites(locataire, cycle.site(), demandes);
    }

    /** Popularité prévue de chaque mets, pour les règles de composition. */
    public static PopularitesCycle domaine(MenusDuCycleVue cycle, List<PopulariteRepasVue> lues, Map<RecetteId, TypePlatId> types) {
        return new PopularitesCycle(lues.stream().collect(Collectors.toMap(PopulariteRepasVue::repas, lue -> PopulariteRepas.repartir(
                cycle.menus().choix(lue.repas()), types, lue.parts(), lue.estimation().observations()))));
    }

    private static Set<TypePlatId> typesOfferts(List<RecetteId> choix, Map<RecetteId, TypePlatId> types) {
        return choix.stream().filter(types::containsKey).map(types::get).collect(Collectors.toSet());
    }
}
