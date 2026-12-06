package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.menu.application.port.MetsMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.PopularitesCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Controles;
import ca.vinaitsolution.vinafoodservice.menu.application.service.PopularitesDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PopulariteRepasVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.PopularitesCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PopularitesCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Popularité prévue des repas composés d'un cycle (VF-17, EF-24), lue par projections (ADR 0003) : chaque mets avec sa popularité
 * prévue et les facteurs de son repas ; vide si le cycle est inconnu, d'un autre tenant ou hors portée.
 */
public class PopularitesCycleGestionnaire {

    private final AccesLectureCycle acces;
    private final MetsMenu mets;
    private final PopularitesDuCycle popularites;
    private final Horloge horloge;

    public PopularitesCycleGestionnaire(AccesLectureCycle acces, MetsMenu mets, PopularitesDuCycle popularites, Horloge horloge) {
        this.acces = acces;
        this.mets = mets;
        this.popularites = popularites;
        this.horloge = horloge;
    }

    public Optional<PopularitesCycleVue> traiter(PopularitesCycleRequete requete) {
        LocalDate date = requete.date().orElseGet(horloge::aujourdhui);
        return acces.menus(requete.locataire(), requete.cycle(), List.of(PermissionMenu.LIRE.code())).map(cycle -> {
            Map<RecetteId, TypePlatId> types = cycle.menus().mets().isEmpty() ? Map.of()
                    : Controles.types(mets.actifs(requete.locataire(), cycle.menus().mets()));
            List<PopulariteRepasVue> lues = popularites.lire(requete.locataire(), cycle, date, types);
            PopularitesCycle parMets = PopularitesDuCycle.domaine(cycle, lues, types);
            return new PopularitesCycleVue(date, lues.stream().map(lue -> repas(cycle, lue, parMets, types)).toList());
        });
    }

    private static PopularitesCycleVue.Repas repas(MenusDuCycleVue cycle, PopulariteRepasVue lue, PopularitesCycle parMets,
                                                   Map<RecetteId, TypePlatId> types) {
        return new PopularitesCycleVue.Repas(lue, cycle.menus().choix(lue.repas()).stream()
                .map(recette -> new PopularitesCycleVue.Mets(recette.valeur(), Optional.ofNullable(types.get(recette)).map(TypePlatId::valeur),
                        parMets.de(lue.repas()).flatMap(popularite -> popularite.de(recette)))).toList());
    }
}
