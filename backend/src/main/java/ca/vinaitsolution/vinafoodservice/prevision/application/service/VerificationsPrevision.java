package ca.vinaitsolution.vinafoodservice.prevision.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.SitesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PermissionPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Vérifications partagées par les saisies de la prévision : un site ouvert de la portée de l'utilisateur pour la permission
 * exercée (hors portée = inconnu, aucune fuite d'existence), un type en vigueur du catalogue désigné pour un rôle.
 */
public record VerificationsPrevision(SitesPrevision sites, TypesPrevision types, PorteeUtilisateur portee) {

    public VerificationsPrevision {
        Objects.requireNonNull(sites, "sites");
        Objects.requireNonNull(types, "types");
        Objects.requireNonNull(portee, "portee");
    }

    public Optional<SiteId> siteAccessible(LocataireId locataire, Optional<UUID> siteId, PermissionPrevision permission) {
        return siteId.map(SiteId::new).filter(site -> portee.autorise(permission.code(), site.valeur().toString())
                && sites.estOuvert(locataire, site));
    }

    public boolean estEnVigueur(LocataireId locataire, String role, Optional<UUID> typeId) {
        return typeId.isPresent() && types.types(locataire, role).orElseGet(List::of).stream()
                .anyMatch(type -> type.id().equals(typeId.get()) && type.estEnVigueur());
    }
}
