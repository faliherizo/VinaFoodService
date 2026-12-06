package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.menu.application.port.DecisionsRecommandationLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ListerDecisionsRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.DecisionRecommandationVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

import java.util.Optional;

/** Décisions enregistrées sur les recommandations d'un cycle (ADR 0143) ; vide si le cycle est inconnu, d'un autre tenant ou hors portée. */
public class ListerDecisionsGestionnaire {

    private final AccesLectureCycle acces;
    private final DecisionsRecommandationLecture decisions;

    public ListerDecisionsGestionnaire(AccesLectureCycle acces, DecisionsRecommandationLecture decisions) {
        this.acces = acces;
        this.decisions = decisions;
    }

    public Optional<Page<DecisionRecommandationVue>> traiter(ListerDecisionsRequete requete) {
        if (!acces.estVisible(requete.locataire(), requete.cycle(), PermissionMenu.LIRE.code())) {
            return Optional.empty();
        }
        return Optional.of(decisions.decisions(requete.locataire(), requete.cycle(), requete.pagination()));
    }
}
