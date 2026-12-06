package ca.vinaitsolution.vinafoodservice.menu.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CycleMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.util.List;
import java.util.Optional;

/**
 * Lectures d'un cycle par les requêtes (ADR 0003 : projections, jamais l'agrégat) : le cycle du tenant n'existe pour l'appelant que
 * si son site est dans la portée de <strong>chacune</strong> des permissions de la route (ADR 0101) ; sinon 404, jamais 403.
 */
public record AccesLectureCycle(CycleMenusLecture lecture, PorteeUtilisateur portee) {

    /** Menus du cycle et son site ; vide si le cycle est inconnu, d'un autre tenant ou hors de la portée d'une des permissions. */
    public Optional<MenusDuCycleVue> menus(LocataireId locataire, CycleId cycle, List<String> permissions) {
        return lecture.menus(locataire, cycle).filter(menus -> permissions.stream()
                .allMatch(permission -> portee.autorise(permission, menus.site().valeur().toString())));
    }

    /** Vrai si le cycle est du tenant et son site dans la portée de la permission. */
    public boolean estVisible(LocataireId locataire, CycleId cycle, String permission) {
        return lecture.cycle(locataire, cycle).filter(detail -> portee.autorise(permission, detail.cycle().siteId().toString()))
                .isPresent();
    }
}
