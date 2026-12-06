package ca.vinaitsolution.vinafoodservice.traiteur.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.CoutsTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.SitesTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.SiteTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.PermissionTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Portée d'organisation du service de traiteur (ADR 0101) : une permission ne vaut que sur les sites de la portée de l'utilisateur.
 * Un site hors portée, inconnu ou d'un autre tenant est traité comme inconnu, sans rien révéler de son existence.
 */
public record PorteeTraiteur(PorteeUtilisateur portee, SitesTraiteur sites) {

    public PorteeTraiteur {
        Objects.requireNonNull(portee, "portee");
        Objects.requireNonNull(sites, "sites");
    }

    /** Le site, s'il est du tenant et que la permission y vaut (ouvert ou fermé). */
    public Optional<SiteTraiteurVue> site(LocataireId locataire, Optional<UUID> siteId, PermissionTraiteur permission) {
        return siteId.map(SiteId::new).filter(site -> autorise(permission, site)).flatMap(site -> sites.site(locataire, site));
    }

    /** La permission vaut-elle sur ce site ? */
    public boolean autorise(PermissionTraiteur permission, SiteId site) {
        return portee.autorise(permission.code(), site.valeur().toString());
    }

    /** L'utilisateur lit-il les coûts de ce site ? */
    public boolean litLesCouts(SiteId site) {
        return portee.autorise(CoutsTraiteur.PERMISSION_LECTURE, site.valeur().toString());
    }
}
