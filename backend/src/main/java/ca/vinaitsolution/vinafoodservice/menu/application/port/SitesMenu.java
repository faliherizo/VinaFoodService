package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;

/** Sites du tenant vus depuis les menus (couche anticorruption vers le module organisation). */
public interface SitesMenu {

    /** Vrai pour un site du tenant ouvert aujourd'hui ; faux pour un site inconnu, fermé ou d'un autre tenant. */
    boolean estOuvert(LocataireId locataire, SiteId site);
}
