package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Contribution;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Fait consolidable : un mets servi, un objet perdu ou une denrée achetée, à un site et à un repas facultatif, avec sa contribution
 * aux deux périodes (VF-24, VF-51) ; une valeur d'inventaire ou une consommation n'a pour objet que son site.
 */
public record FaitRapport(Origine origine, String nom, Contribution contribution) {

    /** Site, type de repas (vide : perte de la journée, achat), objet et, pour un achat, son fournisseur et sa famille. */
    public record Origine(UUID siteId, Optional<UUID> typeRepasId, UUID objetId, Optional<Achat> achat) {

        public Origine {
            Objects.requireNonNull(siteId, "siteId");
            Objects.requireNonNull(typeRepasId, "typeRepasId");
            Objects.requireNonNull(objetId, "objetId");
            Objects.requireNonNull(achat, "achat");
        }

        public Origine(UUID siteId, Optional<UUID> typeRepasId, UUID objetId) {
            this(siteId, typeRepasId, objetId, Optional.empty());
        }
    }

    /** Fournisseur d'un achat et famille d'aliments de la denrée (vide : denrée sans catégorie connue). */
    public record Achat(UUID fournisseurId, Optional<UUID> familleId) {

        public Achat {
            Objects.requireNonNull(fournisseurId, "fournisseurId");
            Objects.requireNonNull(familleId, "familleId");
        }
    }

    public FaitRapport {
        Objects.requireNonNull(origine, "origine");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(contribution, "contribution");
    }
}
