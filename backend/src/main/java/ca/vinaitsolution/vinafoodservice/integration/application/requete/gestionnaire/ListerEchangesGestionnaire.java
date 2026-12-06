package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.integration.application.port.EchangeLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerEchangesRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EchangeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

/** Journal des échanges (résumés), du plus récent au plus ancien ; lecture sur tout le tenant. */
public class ListerEchangesGestionnaire {

    private final EchangeLecture lecture;
    private final PorteeEchanges portee;

    public ListerEchangesGestionnaire(EchangeLecture lecture, PorteeEchanges portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Page<EchangeVue> traiter(ListerEchangesRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        return lecture.echanges(requete.locataire(), requete.fournisseur(), requete.pagination());
    }
}
