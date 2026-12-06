package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurComptableLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ConnecteurComptableVue;
import java.util.Optional;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireConnecteurComptableRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

/** Connecteur financier, santé, prochains chargements et fraîcheur (VF-27) : lecture sur tout le tenant ; vide s'il n'est pas réglé. */
public class LireConnecteurComptableGestionnaire {

    private final ConnecteurComptableLecture lecture;
    private final PorteeEchanges portee;

    public LireConnecteurComptableGestionnaire(ConnecteurComptableLecture lecture, PorteeEchanges portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Optional<ConnecteurComptableVue> traiter(LireConnecteurComptableRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        return lecture.connecteur(requete.locataire());
    }
}
