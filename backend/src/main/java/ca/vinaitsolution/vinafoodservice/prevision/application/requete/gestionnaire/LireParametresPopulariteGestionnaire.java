package ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.LireParametresPopulariteRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ParametresPopulariteVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPopulariteRepository;

/** Paramètres de la popularité du tenant, ou ceux par défaut à la version 0 (VF-17). */
public class LireParametresPopulariteGestionnaire {

    private final ParametresPopulariteRepository parametres;

    public LireParametresPopulariteGestionnaire(ParametresPopulariteRepository parametres) {
        this.parametres = parametres;
    }

    @ReferentielBorne
    public ParametresPopulariteVue traiter(LireParametresPopulariteRequete requete) {
        ParametresPopularite lus = parametres.charger(requete.locataire())
                .orElseGet(() -> ParametresPopularite.parDefaut(requete.locataire()));
        ParametresPopularite.Reglage reglage = lus.reglage();
        return new ParametresPopulariteVue(reglage.strategie().code(), reglage.fenetre().valeur(), reglage.saison().valeur(),
                reglage.minimum().valeur(), lus.revision().version().numero());
    }
}
