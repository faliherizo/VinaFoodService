package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.CoutsPublies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SitesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.SitePilotageIntrouvable;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PermissionPilotage;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Portée d'un rapport (ADR 0101) : un site n'y entre que si l'utilisateur y lit les rapports <strong>et</strong> les coûts — un
 * rapport ne révèle aucun montant que l'écran du coût lui cacherait. L'organisation entière exige ces deux lectures sur tout le
 * tenant.
 */
public record PorteePilotage(PorteeUtilisateur portee, SitesPilotage sites) {

    public PorteePilotage {
        Objects.requireNonNull(portee, "portee");
        Objects.requireNonNull(sites, "sites");
    }

    public List<SitePilotageVue> lisibles(LocataireId locataire) {
        return sites.sites(locataire).stream().filter(site -> lisible(site.id())).toList();
    }

    public boolean organisationEntiere() {
        return portee.installationsAutorisees(PermissionPilotage.LIRE.code()).isEmpty()
                && portee.installationsAutorisees(CoutsPublies.PERMISSION_LECTURE).isEmpty();
    }

    /**
     * Le site demandé, sinon tous les sites lisibles.
     *
     * @throws SitePilotageIntrouvable si le site demandé est hors de la portée, inconnu ou d'un autre tenant
     */
    public List<SitePilotageVue> perimetre(LocataireId locataire, Optional<UUID> site) {
        List<SitePilotageVue> lisibles = lisibles(locataire);
        if (site.isEmpty()) {
            return lisibles;
        }
        List<SitePilotageVue> demande = lisibles.stream().filter(lisible -> lisible.id().equals(site.get())).toList();
        if (demande.isEmpty()) {
            throw new SitePilotageIntrouvable();
        }
        return demande;
    }

    private boolean lisible(UUID site) {
        return portee.autorise(PermissionPilotage.LIRE.code(), site.toString())
                && portee.autorise(CoutsPublies.PERMISSION_LECTURE, site.toString());
    }
}
