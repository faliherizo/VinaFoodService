package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.ObjetInterneVue;

import java.util.List;

/** Sites du tenant que désigne un centre de coûts (couche anticorruption vers l'organisation, VF-27), triés par code. */
public interface SitesComptables {

    @ReferentielBorne
    List<ObjetInterneVue> sites(LocataireId locataire);
}
