package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PerteObjetVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Contribution;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Fait consolidable : un mets servi, un objet perdu ou une denrée achetée, à un site et à un repas facultatif, avec sa contribution
 * aux deux périodes (VF-24, VF-51) ; une valeur d'inventaire ou une consommation n'a pour objet que son site. Le fait porte le
 * prestataire en vigueur à sa date quand le rapport l'attribue (VF-98, ADR 0207).
 */
public record FaitRapport(Origine origine, String nom, Contribution contribution) {

    /**
     * Site, type de repas (vide : perte de la journée, achat), objet ; pour un achat, son fournisseur et sa famille ; pour une perte, sa
     * catégorie et sa cause ; prestataire attribué (vide : aucun ce jour-là, ou rapport sans attribution).
     */
    public record Origine(UUID siteId, Optional<UUID> typeRepasId, UUID objetId, Optional<Achat> achat,
                          Optional<PerteObjetVue.Classement> classement, Optional<UUID> prestataireId) {

        public Origine {
            Objects.requireNonNull(siteId, "siteId");
            Objects.requireNonNull(typeRepasId, "typeRepasId");
            Objects.requireNonNull(objetId, "objetId");
            Objects.requireNonNull(achat, "achat");
            Objects.requireNonNull(classement, "classement");
            Objects.requireNonNull(prestataireId, "prestataireId");
        }

        public Origine(UUID siteId, Optional<UUID> typeRepasId, UUID objetId, Optional<Achat> achat) {
            this(siteId, typeRepasId, objetId, achat, Optional.empty(), Optional.empty());
        }

        public Origine(UUID siteId, Optional<UUID> typeRepasId, UUID objetId) {
            this(siteId, typeRepasId, objetId, Optional.empty());
        }

        /** La même origine, attribuée à ce prestataire. */
        public Origine attribuee(Optional<UUID> prestataire) {
            return new Origine(siteId, typeRepasId, objetId, achat, classement, prestataire);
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

    /** Le même fait, attribué à ce prestataire. */
    public FaitRapport attribue(Optional<UUID> prestataire) {
        return new FaitRapport(origine.attribuee(prestataire), nom, contribution);
    }
}
