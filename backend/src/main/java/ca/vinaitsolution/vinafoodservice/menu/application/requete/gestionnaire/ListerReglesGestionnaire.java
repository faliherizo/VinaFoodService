package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReglesLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ListerReglesRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RegleVue;

import java.util.List;

/** Règles de composition du tenant, actives ou non, avec leur version (VF-08, CA-5). */
public class ListerReglesGestionnaire {

    private final ReglesLecture regles;

    public ListerReglesGestionnaire(ReglesLecture regles) {
        this.regles = regles;
    }

    @ReferentielBorne
    public List<RegleVue> traiter(ListerReglesRequete requete) {
        return regles.regles(requete.locataire());
    }
}
