package ca.vinaitsolution.vinafoodservice.traiteur.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.MetsTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.requete.ListerMetsTraiteurRequete;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.MetsTraiteurVue;

/** Mets actifs du bottin, par nom, proposables par le chef. */
public class ListerMetsTraiteurGestionnaire {

    private final MetsTraiteur mets;

    public ListerMetsTraiteurGestionnaire(MetsTraiteur mets) {
        this.mets = mets;
    }

    public Page<MetsTraiteurVue> traiter(ListerMetsTraiteurRequete requete) {
        return mets.actifs(requete.locataire(), requete.pagination());
    }
}
