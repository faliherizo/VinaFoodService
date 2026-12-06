package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Contribution;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Fait consolidable : un mets servi, ou un objet perdu, à un site et à un repas facultatif, avec sa contribution aux deux périodes
 * (VF-24).
 */
public record FaitRapport(Origine origine, String nom, Contribution contribution) {

    /** Site, type de repas (vide : perte de la journée) et mets ou objet perdu. */
    public record Origine(UUID siteId, Optional<UUID> typeRepasId, UUID objetId) {

        public Origine {
            Objects.requireNonNull(siteId, "siteId");
            Objects.requireNonNull(typeRepasId, "typeRepasId");
            Objects.requireNonNull(objetId, "objetId");
        }
    }

    public FaitRapport {
        Objects.requireNonNull(origine, "origine");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(contribution, "contribution");
    }
}
