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
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Portée d'un rapport (ADR 0101) : un site n'y entre que si l'utilisateur y lit les rapports <strong>et</strong> les coûts — un
 * rapport ne révèle aucun montant que l'écran du coût lui cacherait. L'organisation entière exige ces deux lectures sur tout le
 * tenant. Un rapport qui lit un autre module exige en plus la lecture de ce module sur le site (VF-51, {@link LecturesRapport}).
 */
public record PorteePilotage(PorteeUtilisateur portee, SitesPilotage sites) {

    public PorteePilotage {
        Objects.requireNonNull(portee, "portee");
        Objects.requireNonNull(sites, "sites");
    }

    public List<SitePilotageVue> lisibles(LocataireId locataire) {
        return lisibles(locataire, Set.of());
    }

    /** Sites où l'utilisateur lit les rapports, les coûts et chacune de ces lectures supplémentaires. */
    public List<SitePilotageVue> lisibles(LocataireId locataire, Set<String> lectures) {
        return sites.sites(locataire).stream().filter(site -> lisible(site.id(), lectures)).toList();
    }

    public boolean organisationEntiere() {
        return organisationEntiere(Set.of());
    }

    /** Les rapports, les coûts et ces lectures supplémentaires valent-ils sur tout le tenant ? */
    public boolean organisationEntiere(Set<String> lectures) {
        return exigees(lectures).allMatch(permission -> portee.installationsAutorisees(permission).isEmpty());
    }

    /**
     * Le site demandé, sinon tous les sites lisibles.
     *
     * @throws SitePilotageIntrouvable si le site demandé est hors de la portée, inconnu ou d'un autre tenant
     */
    public List<SitePilotageVue> perimetre(LocataireId locataire, Optional<UUID> site) {
        return perimetre(locataire, site, Set.of());
    }

    /**
     * Le site demandé, sinon tous les sites lisibles, avec ces lectures supplémentaires.
     *
     * @throws SitePilotageIntrouvable si le site demandé est hors de la portée, inconnu ou d'un autre tenant
     */
    public List<SitePilotageVue> perimetre(LocataireId locataire, Optional<UUID> site, Set<String> lectures) {
        List<SitePilotageVue> lisibles = lisibles(locataire, lectures);
        if (site.isEmpty()) {
            return lisibles;
        }
        List<SitePilotageVue> demande = lisibles.stream().filter(lisible -> lisible.id().equals(site.get())).toList();
        if (demande.isEmpty()) {
            throw new SitePilotageIntrouvable();
        }
        return demande;
    }

    private boolean lisible(UUID site, Set<String> lectures) {
        return exigees(lectures).allMatch(permission -> portee.autorise(permission, site.toString()));
    }

    private static Stream<String> exigees(Set<String> lectures) {
        return Stream.concat(Stream.of(PermissionPilotage.LIRE.code(), CoutsPublies.PERMISSION_LECTURE), lectures.stream());
    }
}
