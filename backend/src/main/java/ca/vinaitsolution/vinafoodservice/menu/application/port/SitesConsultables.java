package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.SiteConsultableVue;

import java.util.List;

/** Sites du tenant dont on peut lire le menu du jour (couche anticorruption vers le module organisation, VF-42). */
public interface SitesConsultables {

    /** Sites du tenant, ouverts ou non (référentiel borné à 200). */
    @ReferentielBorne
    List<SiteConsultableVue> sites(LocataireId locataire);
}
