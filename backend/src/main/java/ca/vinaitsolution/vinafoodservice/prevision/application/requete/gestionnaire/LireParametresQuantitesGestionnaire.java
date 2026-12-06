package ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.LireParametresQuantitesRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.ParametresQuantitesVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresQuantitesRepository;

/** Paramètres des quantités recommandées du tenant, ou ceux par défaut à la version 0 (VF-18). */
public class LireParametresQuantitesGestionnaire {

    private final ParametresQuantitesRepository parametres;

    public LireParametresQuantitesGestionnaire(ParametresQuantitesRepository parametres) {
        this.parametres = parametres;
    }

    @ReferentielBorne
    public ParametresQuantitesVue traiter(LireParametresQuantitesRequete requete) {
        ParametresQuantites lus = parametres.charger(requete.locataire())
                .orElseGet(() -> ParametresQuantites.parDefaut(requete.locataire()));
        ParametresQuantites.Reglage reglage = lus.reglage();
        return new ParametresQuantitesVue(reglage.strategie().code(), reglage.fenetre().valeur(), reglage.minimum().valeur(),
                reglage.deduireSurplus(), lus.revision().version().numero());
    }
}
