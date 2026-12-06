package ca.vinaitsolution.vinafoodservice.menu.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleDetailVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Variations;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Un cycle lu par projections pour être simulé (ADR 0003) : son détail (version, état) et ses menus. */
public record CycleSimulable(CycleDetailVue detail, MenusDuCycleVue menus) {

    public CycleSimulable {
        Objects.requireNonNull(detail, "detail");
        Objects.requireNonNull(menus, "menus");
    }

    /** Le cycle du tenant dont le site est dans la portée de chacune des permissions ; vide sinon (404, ADR 0101). */
    public static Optional<CycleSimulable> lire(AccesLectureCycle acces, LocataireId locataire, CycleId cycle, List<String> permissions) {
        return acces.menus(locataire, cycle, permissions).flatMap(menus -> acces.lecture().cycle(locataire, cycle)
                .map(detail -> new CycleSimulable(detail, menus)));
    }

    /** La demande de simulation de ce cycle sur une période, avec ces variations. */
    public Simulateur.Demande demande(Horizon periode, Variations variations) {
        return new Simulateur.Demande(detail, menus, periode, variations);
    }
}
