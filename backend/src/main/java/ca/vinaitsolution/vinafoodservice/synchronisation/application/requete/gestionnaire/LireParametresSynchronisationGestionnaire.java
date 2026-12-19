package ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.port.ReglageHorsLigneLecture;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.requete.LireParametresSynchronisationRequete;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.vue.ParametresSynchronisationVue;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.DureeHorsLigne;

/** Paramètres de la synchronisation du tenant, ou la durée par défaut à la version 0 (VF-40). */
public class LireParametresSynchronisationGestionnaire {

    private final ReglageHorsLigneLecture reglages;

    public LireParametresSynchronisationGestionnaire(ReglageHorsLigneLecture reglages) {
        this.reglages = reglages;
    }

    @ReferentielBorne
    public ParametresSynchronisationVue traiter(LireParametresSynchronisationRequete requete) {
        return reglages.reglage(requete.locataire())
                .orElseGet(() -> new ParametresSynchronisationVue(DureeHorsLigne.PAR_DEFAUT.heures(), 0));
    }
}
