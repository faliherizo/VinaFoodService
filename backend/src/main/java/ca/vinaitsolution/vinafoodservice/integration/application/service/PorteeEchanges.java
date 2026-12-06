package ca.vinaitsolution.vinafoodservice.integration.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.integration.domaine.exception.EchangesHorsPortee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.PermissionIntegration;

import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Portée des échanges (ADR 0107) : les connecteurs, le journal et les envois valent pour tout le tenant ; les avis de livraison se lisent
 * sur les sites où la permission vaut (chef de site, gérant prestataire), ou partout pour qui lit le module sur tout le tenant.
 */
public record PorteeEchanges(PorteeUtilisateur portee) {

    public PorteeEchanges {
        Objects.requireNonNull(portee, "portee");
    }

    /** @throws EchangesHorsPortee si la permission ne vaut pas sur tout le tenant */
    public void exigerToutLeTenant(PermissionIntegration permission) {
        if (portee.installationsAutorisees(permission.code()).isPresent()) {
            throw new EchangesHorsPortee();
        }
    }

    /** Sites dont les avis sont visibles ; vide : tout le tenant. */
    public Optional<Set<UUID>> sitesDesAvis() {
        Optional<Set<UUID>> lecture = portee.installationsAutorisees(PermissionIntegration.LIRE.code());
        Optional<Set<UUID>> avis = portee.installationsAutorisees(PermissionIntegration.LIRE_AVIS.code());
        if (lecture.isEmpty() || avis.isEmpty()) {
            return Optional.empty();
        }
        Set<UUID> sites = new HashSet<>(lecture.get());
        sites.addAll(avis.get());
        return Optional.of(Set.copyOf(sites));
    }
}
