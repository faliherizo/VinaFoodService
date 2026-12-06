package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurComptableLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CorrespondanceVue;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerCorrespondancesComptablesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

/** Correspondances du tenant, paginées (VF-27) : lecture sur tout le tenant. */
public class ListerCorrespondancesComptablesGestionnaire {

    private final ConnecteurComptableLecture lecture;
    private final PorteeEchanges portee;

    public ListerCorrespondancesComptablesGestionnaire(ConnecteurComptableLecture lecture, PorteeEchanges portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Page<CorrespondanceVue> traiter(ListerCorrespondancesComptablesRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        return lecture.correspondances(requete.locataire(), requete.type(), requete.pagination());
    }
}
