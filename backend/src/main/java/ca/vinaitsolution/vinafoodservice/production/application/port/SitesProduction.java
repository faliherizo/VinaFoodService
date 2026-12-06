package ca.vinaitsolution.vinafoodservice.production.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;

/** Sites du tenant vus depuis la production (couche anticorruption vers le module organisation). */
public interface SitesProduction {

    /** Vrai pour un site du tenant ouvert aujourd'hui ; faux pour un site inconnu, fermé ou d'un autre tenant. */
    boolean estOuvert(LocataireId locataire, SiteId site);

    /** Vrai pour un site du tenant, ouvert ou fermé (un site fermé garde ses registres lisibles). */
    boolean existe(LocataireId locataire, SiteId site);
}
