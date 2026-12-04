package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.SitesConnus;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PermissionPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

import java.util.Objects;

/**
 * Site consultable par une lecture de la prévision (VF-16, CA-4, CA-5) : dans la portée de lecture de l'utilisateur et connu du
 * tenant. Un site hors portée, inconnu ou d'un autre tenant rend la même réponse (404), sans rien révéler de son existence.
 */
public record SiteLisible(PorteeUtilisateur portee, SitesConnus sites) {

    public SiteLisible {
        Objects.requireNonNull(portee, "portee");
        Objects.requireNonNull(sites, "sites");
    }

    public void verifier(LocataireId locataire, SiteId site) {
        if (!portee.autorise(PermissionPrevision.LIRE.code(), site.valeur().toString()) || !sites.existe(locataire, site)) {
            throw new SiteIntrouvable();
        }
    }
}
