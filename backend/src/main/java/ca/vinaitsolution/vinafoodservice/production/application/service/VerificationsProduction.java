package ca.vinaitsolution.vinafoodservice.production.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.port.ReferencesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.SitesProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.PermissionProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Vérifications partagées par les écritures de la production : un site ouvert de la portée de l'utilisateur pour la permission
 * exercée (hors portée = inconnu, aucune fuite d'existence), une valeur en vigueur du catalogue désigné pour un rôle.
 */
public record VerificationsProduction(SitesProduction sites, ReferencesProduction references, PorteeUtilisateur portee) {

    public VerificationsProduction {
        Objects.requireNonNull(sites, "sites");
        Objects.requireNonNull(references, "references");
        Objects.requireNonNull(portee, "portee");
    }

    public Optional<SiteId> siteAccessible(LocataireId locataire, Optional<UUID> siteId) {
        return siteId.map(SiteId::new).filter(site -> estDansLaPortee(site) && sites.estOuvert(locataire, site));
    }

    /** Le site est-il dans la portée d'écriture de l'utilisateur ? */
    public boolean estDansLaPortee(SiteId site) {
        return portee.autorise(PermissionProduction.ENREGISTRER.code(), site.valeur().toString());
    }

    public boolean estEnVigueur(LocataireId locataire, String role, Optional<UUID> valeur) {
        return valeur.isPresent() && references.valeurs(locataire, role).orElseGet(List::of).stream()
                .anyMatch(reference -> reference.id().equals(valeur.get()) && reference.estEnVigueur());
    }
}
