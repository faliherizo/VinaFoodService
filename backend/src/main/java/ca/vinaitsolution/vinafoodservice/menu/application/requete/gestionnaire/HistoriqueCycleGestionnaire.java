package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.menu.application.port.HistoriqueMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.HistoriqueCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ModificationMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

import java.util.Optional;

/** Historique des remplacements de repas d'un cycle (VF-08, CA-14, EF-27) ; vide si le cycle est inconnu ou hors portée. */
public class HistoriqueCycleGestionnaire {

    private final AccesCycle acces;
    private final HistoriqueMenusLecture historique;

    public HistoriqueCycleGestionnaire(AccesCycle acces, HistoriqueMenusLecture historique) {
        this.acces = acces;
        this.historique = historique;
    }

    public Optional<Page<ModificationMenuVue>> traiter(HistoriqueCycleRequete requete) {
        return acces.lire(requete.locataire(), requete.cycle(), PermissionMenu.LIRE)
                .map(cycle -> historique.modifications(requete.locataire(), cycle.id(), requete.pagination()));
    }
}
