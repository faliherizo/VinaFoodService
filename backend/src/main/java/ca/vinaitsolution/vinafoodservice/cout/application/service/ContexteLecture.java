package ca.vinaitsolution.vinafoodservice.cout.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.SitesCout;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.SiteCoutIntrouvable;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.PermissionCout;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Portée de l'utilisateur de la requête (ADR 0101), sites du tenant et horloge : le site lu et la date des prix d'une lecture de
 * coûts. Un site hors portée, inconnu ou d'un autre tenant rend la même réponse (404), sans rien révéler de son existence.
 */
public record ContexteLecture(PorteeUtilisateur portee, SitesCout sites, Horloge horloge) {

    public ContexteLecture {
        Objects.requireNonNull(portee, "portee");
        Objects.requireNonNull(sites, "sites");
        Objects.requireNonNull(horloge, "horloge");
    }

    /** @throws SiteCoutIntrouvable si le site est hors de la portée de lecture des coûts, inconnu ou d'un autre tenant */
    public void exigerSite(LocataireId locataire, SiteId site) {
        if (!portee.autorise(PermissionCout.LIRE.code(), site.valeur().toString()) || !sites.existe(locataire, site)) {
            throw new SiteCoutIntrouvable();
        }
    }

    /** La date demandée, sinon le jour de l'horloge. */
    public LocalDate jour(Optional<LocalDate> demande) {
        return demande.orElseGet(horloge::aujourdhui);
    }
}
