package ca.vinaitsolution.vinafoodservice.pilotage.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;

import java.util.List;

/** Sites du tenant, triés par code (couche anticorruption vers l'organisation ; référentiel borné à 200). */
public interface SitesPilotage {

    @ReferentielBorne
    List<SitePilotageVue> sites(LocataireId locataire);
}
