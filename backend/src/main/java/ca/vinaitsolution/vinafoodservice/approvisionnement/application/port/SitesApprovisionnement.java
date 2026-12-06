package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.SiteVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Optional;

/** Sites du tenant vus de l'approvisionnement (couche anticorruption vers l'organisation) ; vide pour un site inconnu. */
public interface SitesApprovisionnement {

    Optional<SiteVue> site(LocataireId locataire, SiteId site);
}
