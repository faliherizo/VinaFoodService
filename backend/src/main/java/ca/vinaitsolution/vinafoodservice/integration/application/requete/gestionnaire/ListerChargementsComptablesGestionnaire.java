package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurComptableLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ChargementComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerChargementsComptablesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

/** Journal des chargements comptables, paginé (VF-27) : lecture sur tout le tenant. */
public class ListerChargementsComptablesGestionnaire {

    private final ConnecteurComptableLecture lecture;
    private final PorteeEchanges portee;

    public ListerChargementsComptablesGestionnaire(ConnecteurComptableLecture lecture, PorteeEchanges portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Page<ChargementComptableVue> traiter(ListerChargementsComptablesRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        return lecture.chargements(requete.locataire(), requete.pagination());
    }
}
