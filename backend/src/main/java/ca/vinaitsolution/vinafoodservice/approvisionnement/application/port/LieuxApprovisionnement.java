package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.LieuReceptionVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;

/** Lieux de stockage d'un site vus de l'approvisionnement (couche anticorruption vers l'organisation, VF-91) ; vide si inconnu. */
public interface LieuxApprovisionnement {

    @ReferentielBorne
    List<LieuReceptionVue> lieux(LocataireId locataire, SiteId site);
}
