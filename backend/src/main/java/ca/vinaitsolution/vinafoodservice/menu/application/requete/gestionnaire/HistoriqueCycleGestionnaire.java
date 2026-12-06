package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.menu.application.port.HistoriqueMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.HistoriqueCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ModificationMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

import java.util.Optional;

/**
 * Historique des remplacements de repas d'un cycle (VF-08, CA-14, EF-27), l'accès vérifié sur la projection du cycle (ADR 0003) ;
 * vide si le cycle est inconnu ou hors portée.
 */
public class HistoriqueCycleGestionnaire {

    private final AccesLectureCycle acces;
    private final HistoriqueMenusLecture historique;

    public HistoriqueCycleGestionnaire(AccesLectureCycle acces, HistoriqueMenusLecture historique) {
        this.acces = acces;
        this.historique = historique;
    }

    public Optional<Page<ModificationMenuVue>> traiter(HistoriqueCycleRequete requete) {
        if (!acces.estVisible(requete.locataire(), requete.cycle(), PermissionMenu.LIRE.code())) {
            return Optional.empty();
        }
        return Optional.of(historique.modifications(requete.locataire(), requete.cycle(), requete.pagination()));
    }
}
