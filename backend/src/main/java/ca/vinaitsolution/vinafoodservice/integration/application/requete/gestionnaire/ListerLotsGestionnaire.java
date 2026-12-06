package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.integration.application.port.LotRepriseLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerLotsRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LotRepriseVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

/** Lots de reprise du tenant, du plus récent au plus ancien (VF-29). */
public class ListerLotsGestionnaire {

    private final LotRepriseLecture lecture;
    private final PorteeReprise portee;

    public ListerLotsGestionnaire(LotRepriseLecture lecture, PorteeReprise portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Page<LotRepriseVue> traiter(ListerLotsRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        return lecture.lots(requete.locataire(), requete.pagination());
    }
}
