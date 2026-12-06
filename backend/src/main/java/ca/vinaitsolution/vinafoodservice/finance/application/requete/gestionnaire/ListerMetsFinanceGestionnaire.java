package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ObjetsFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerMetsFinanceRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ObjetFinanceVue;

/** Mets actifs du bottin qu'une production centralisée peut transférer, par nom. */
public class ListerMetsFinanceGestionnaire {

    private final ObjetsFinance objets;

    public ListerMetsFinanceGestionnaire(ObjetsFinance objets) {
        this.objets = objets;
    }

    public Page<ObjetFinanceVue> traiter(ListerMetsFinanceRequete requete) {
        return objets.metsActifs(requete.locataire(), requete.pagination());
    }
}
