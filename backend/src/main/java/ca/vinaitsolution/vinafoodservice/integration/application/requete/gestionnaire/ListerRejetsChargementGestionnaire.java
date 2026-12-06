package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ConnecteurComptableLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneRejeteeVue;
import java.util.Optional;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerRejetsChargementRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

/** Lignes en quarantaine d'un chargement, paginées (VF-27) : lecture sur tout le tenant ; vide si le chargement est inconnu. */
public class ListerRejetsChargementGestionnaire {

    private final ConnecteurComptableLecture lecture;
    private final PorteeEchanges portee;

    public ListerRejetsChargementGestionnaire(ConnecteurComptableLecture lecture, PorteeEchanges portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    public Optional<Page<LigneRejeteeVue>> traiter(ListerRejetsChargementRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        return lecture.rejets(requete.locataire(), requete.chargement(), requete.pagination());
    }
}
