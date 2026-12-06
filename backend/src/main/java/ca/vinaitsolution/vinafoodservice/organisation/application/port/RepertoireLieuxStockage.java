package ca.vinaitsolution.vinafoodservice.organisation.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.LieuStockageVue;

import java.util.List;

/**
 * Port publié aux autres modules (VF-13) : les lieux de stockage d'un site, avec leur type ; vide pour un site inconnu, mal
 * formé ou d'un autre tenant. Aucun type du domaine d'organisation ne traverse la frontière.
 */
public interface RepertoireLieuxStockage {

    @ReferentielBorne
    List<LieuStockageVue> lieux(LocataireId locataire, String site);
}
