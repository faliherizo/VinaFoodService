package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.finance.application.port.TauxChangeLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerTauxChangeRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.TauxChangeVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;

/** Liste paginée des taux de change du tenant (VF-44 ; ADR 0172) ; une devise mal formée est refusée sur le champ {@code devise}. */
public class ListerTauxChangeGestionnaire {

    private final TauxChangeLecture lecture;

    public ListerTauxChangeGestionnaire(TauxChangeLecture lecture) {
        this.lecture = lecture;
    }

    public Page<TauxChangeVue> traiter(ListerTauxChangeRequete requete) {
        return lecture.taux(requete.locataire(), requete.devise().map(Devise::new), requete.pagination());
    }
}
