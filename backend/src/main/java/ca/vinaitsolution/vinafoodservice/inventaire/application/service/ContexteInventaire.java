package ca.vinaitsolution.vinafoodservice.inventaire.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.SitesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.SiteInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.SiteInventaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.util.List;
import java.util.Objects;

/**
 * Portée de l'utilisateur de la requête (ADR 0101) et sites du tenant : un site hors de la portée de la permission, inconnu ou d'un
 * autre tenant rend la même réponse (404), sans rien révéler de son existence.
 */
public record ContexteInventaire(PorteeUtilisateur portee, SitesInventaire sites) {

    public ContexteInventaire {
        Objects.requireNonNull(portee, "portee");
        Objects.requireNonNull(sites, "sites");
    }

    /** @throws SiteInventaireIntrouvable si le site est hors de la portée de la permission, inconnu ou d'un autre tenant */
    public SiteInventaireVue exigerSite(LocataireId locataire, SiteId site, PermissionInventaire permission) {
        if (!autorise(site, permission)) {
            throw new SiteInventaireIntrouvable();
        }
        return sites.site(locataire, site).orElseThrow(SiteInventaireIntrouvable::new);
    }

    /** La permission vaut-elle sur ce site ? */
    public boolean autorise(SiteId site, PermissionInventaire permission) {
        return portee.autorise(permission.code(), site.valeur().toString());
    }

    /** Sites du tenant où l'utilisateur lit l'inventaire. */
    public List<SiteInventaireVue> sitesLisibles(LocataireId locataire) {
        return sites.sites(locataire).stream().filter(site -> autorise(new SiteId(site.id()), PermissionInventaire.LIRE)).toList();
    }
}
