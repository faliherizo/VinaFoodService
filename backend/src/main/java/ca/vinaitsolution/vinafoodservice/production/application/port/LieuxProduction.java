package ca.vinaitsolution.vinafoodservice.production.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.vue.LieuProductionVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;

import java.util.List;

/** Lieux de stockage d'un site (couche anticorruption vers organisation) ; vide pour un site inconnu ou d'un autre tenant. */
public interface LieuxProduction {

    @ReferentielBorne
    List<LieuProductionVue> lieux(LocataireId locataire, SiteId site);
}
