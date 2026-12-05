package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ControlerCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Controles;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RapportControleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

import java.time.LocalDate;
import java.util.Optional;

/** Rapport des règles actives sur un cycle (VF-08, CA-11) ; vide s'il est inconnu, d'un autre tenant ou hors portée. */
public class ControlerCycleGestionnaire {

    private final AccesCycle acces;
    private final Controles controles;
    private final Horloge horloge;

    public ControlerCycleGestionnaire(AccesCycle acces, Controles controles, Horloge horloge) {
        this.acces = acces;
        this.controles = controles;
        this.horloge = horloge;
    }

    public Optional<RapportControleVue> traiter(ControlerCycleRequete requete) {
        LocalDate date = requete.date().orElseGet(horloge::aujourdhui);
        return acces.lire(requete.locataire(), requete.cycle(), PermissionMenu.LIRE)
                .map(cycle -> new RapportControleVue(date, controles.rapport(cycle, date)));
    }
}
