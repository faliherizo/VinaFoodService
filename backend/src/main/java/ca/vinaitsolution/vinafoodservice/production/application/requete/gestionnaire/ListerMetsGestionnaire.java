package ca.vinaitsolution.vinafoodservice.production.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.production.application.port.MetsProduction;
import ca.vinaitsolution.vinafoodservice.production.application.requete.ListerMetsRequete;
import ca.vinaitsolution.vinafoodservice.production.application.vue.MetsProductionVue;

/** Mets actifs du bottin, par page, pour choisir ce qui se produit, reste ou se perd. */
public class ListerMetsGestionnaire {

    private final MetsProduction mets;

    public ListerMetsGestionnaire(MetsProduction mets) {
        this.mets = mets;
    }

    public Page<MetsProductionVue> traiter(ListerMetsRequete requete) {
        return mets.actifs(requete.locataire(), requete.pagination());
    }
}
