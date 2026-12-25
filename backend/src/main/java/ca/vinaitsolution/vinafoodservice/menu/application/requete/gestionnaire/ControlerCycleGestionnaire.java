package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ControlerCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Controles;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RapportControleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ReglesFigees;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Rapport des règles sur un cycle (VF-08, CA-11), lu par projections (ADR 0003) : celles figées à son approbation, sinon les règles
 * actives qui visent son site (VF-90) ; vide s'il est inconnu, d'un autre tenant ou hors portée.
 */
public class ControlerCycleGestionnaire {

    private final AccesLectureCycle acces;
    private final Controles controles;
    private final Horloge horloge;

    public ControlerCycleGestionnaire(AccesLectureCycle acces, Controles controles, Horloge horloge) {
        this.acces = acces;
        this.controles = controles;
        this.horloge = horloge;
    }

    public Optional<RapportControleVue> traiter(ControlerCycleRequete requete) {
        LocalDate date = requete.date().orElseGet(horloge::aujourdhui);
        return acces.menus(requete.locataire(), requete.cycle(), List.of(PermissionMenu.LIRE.code()))
                .map(cycle -> new RapportControleVue(date, controles.rapport(requete.locataire(), cycle, date),
                        cycle.reglesFigees().map(ReglesFigees::le)));
    }
}
