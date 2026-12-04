package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.menu.application.port.JourneesThematiques;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ListerJourneesThematiquesRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.JourneeThematiqueVue;

import java.util.List;

/** Journées thématiques du catalogue que le tenant a désigné, retirées comprises (un cycle peut en citer une). */
public class ListerJourneesThematiquesGestionnaire {

    private final JourneesThematiques journees;

    public ListerJourneesThematiquesGestionnaire(JourneesThematiques journees) {
        this.journees = journees;
    }

    @ReferentielBorne
    public List<JourneeThematiqueVue> traiter(ListerJourneesThematiquesRequete requete) {
        return journees.journees(requete.locataire());
    }
}
