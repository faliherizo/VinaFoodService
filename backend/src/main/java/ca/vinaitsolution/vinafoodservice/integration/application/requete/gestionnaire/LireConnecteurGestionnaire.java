package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireConnecteurRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ConnecteurVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

import java.util.Optional;

/** Connecteur d'un fournisseur, sa santé et sa version ; vide s'il n'a jamais été réglé. */
public class LireConnecteurGestionnaire {

    private final ConnecteurLecture lecture;
    private final PorteeEchanges portee;

    public LireConnecteurGestionnaire(ConnecteurLecture lecture, PorteeEchanges portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Optional<ConnecteurVue> traiter(LireConnecteurRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        return lecture.connecteur(requete.locataire(), requete.fournisseur());
    }
}
