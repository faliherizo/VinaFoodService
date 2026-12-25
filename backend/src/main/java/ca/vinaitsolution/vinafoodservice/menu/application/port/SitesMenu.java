package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeSiteId;

import java.util.Optional;

/** Sites du tenant vus depuis les menus (couche anticorruption vers le module organisation). */
public interface SitesMenu {

    /** Vrai pour un site du tenant ouvert aujourd'hui ; faux pour un site inconnu, fermé ou d'un autre tenant. */
    boolean estOuvert(LocataireId locataire, SiteId site);

    /** Type du site, donnée du tenant (VF-90) ; vide pour un site sans type, inconnu ou d'un autre tenant. */
    Optional<TypeSiteId> typeSite(LocataireId locataire, SiteId site);
}
