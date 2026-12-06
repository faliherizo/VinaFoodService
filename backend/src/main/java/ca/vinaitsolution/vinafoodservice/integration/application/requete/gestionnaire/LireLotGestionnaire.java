package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.integration.application.port.LotRepriseLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireLotRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LotRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

import java.util.Optional;

/** Un lot de reprise, ses compteurs et sa version (VF-29) ; vide s'il est inconnu ou d'un autre tenant. */
public class LireLotGestionnaire {

    private final LotRepriseLecture lecture;
    private final PorteeReprise portee;

    public LireLotGestionnaire(LotRepriseLecture lecture, PorteeReprise portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Optional<LotRepriseVue> traiter(LireLotRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        return lecture.lot(requete.locataire(), requete.lot());
    }
}
