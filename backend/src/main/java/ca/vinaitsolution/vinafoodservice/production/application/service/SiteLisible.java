package ca.vinaitsolution.vinafoodservice.production.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.port.SitesProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PermissionProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;

import java.util.Objects;

/**
 * Site consultable par une lecture de la production : dans la portée de lecture de l'utilisateur et connu du tenant (ouvert ou
 * fermé). Un site hors portée, inconnu ou d'un autre tenant rend la même réponse (404), sans rien révéler de son existence.
 */
public record SiteLisible(PorteeUtilisateur portee, SitesProduction sites) {

    public SiteLisible {
        Objects.requireNonNull(portee, "portee");
        Objects.requireNonNull(sites, "sites");
    }

    public void verifier(LocataireId locataire, SiteId site) {
        if (!portee.autorise(PermissionProduction.LIRE.code(), site.valeur().toString()) || !sites.existe(locataire, site)) {
            throw new SiteIntrouvable();
        }
    }
}
