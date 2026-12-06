package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.integration.application.port.EchangeLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerEnvoisBonsRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EnvoiBonVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

/** État d'envoi des bons par API (EF-37), du plus récemment programmé au plus ancien ; lecture sur tout le tenant. */
public class ListerEnvoisBonsGestionnaire {

    private final EchangeLecture lecture;
    private final PorteeEchanges portee;

    public ListerEnvoisBonsGestionnaire(EchangeLecture lecture, PorteeEchanges portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Page<EnvoiBonVue> traiter(ListerEnvoisBonsRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        return lecture.envois(requete.locataire(), requete.etat(), requete.pagination());
    }
}
