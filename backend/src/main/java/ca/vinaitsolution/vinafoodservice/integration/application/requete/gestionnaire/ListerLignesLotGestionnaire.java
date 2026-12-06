package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.integration.application.port.LotRepriseLecture;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.ListerLignesLotRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeReprise;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.LigneLotVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.LotRepriseIntrouvable;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

/** Rapport d'un lot, ligne par ligne et champ par champ, filtré par statut (VF-29). */
public class ListerLignesLotGestionnaire {

    private final LotRepriseLecture lecture;
    private final PorteeReprise portee;

    public ListerLignesLotGestionnaire(LotRepriseLecture lecture, PorteeReprise portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    /** @throws LotRepriseIntrouvable si le lot est inconnu ou d'un autre tenant */
    public Page<LigneLotVue> traiter(ListerLignesLotRequete requete) {
        portee.exigerToutLeTenant(PermissionIntegration.LIRE);
        lecture.lot(requete.locataire(), requete.lot()).orElseThrow(LotRepriseIntrouvable::new);
        return lecture.lignes(requete.locataire(), requete.lot(), requete.statut(), requete.pagination());
    }
}
