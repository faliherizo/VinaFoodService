package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurComptableLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EnvoiComptableVue;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerEnvoisComptablesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

/** Envois de la boîte d'envoi comptable, paginés (VF-27) : lecture sur tout le tenant. */
public class ListerEnvoisComptablesGestionnaire {

    private final ConnecteurComptableLecture lecture;
    private final PorteeEchanges portee;

    public ListerEnvoisComptablesGestionnaire(ConnecteurComptableLecture lecture, PorteeEchanges portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Page<EnvoiComptableVue> traiter(ListerEnvoisComptablesRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        return lecture.envois(requete.locataire(), requete.etat(), requete.pagination());
    }
}
