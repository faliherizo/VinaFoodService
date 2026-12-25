package ca.vinaitsolution.vinafoodservice.production.application.vue;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Pertes en vigueur d'un objet (mets ou denrée, {@code nature}) à un site et à un repas facultatif, sur une fenêtre (VF-24) : portions
 * perdues (mets seulement, zéro pour une denrée), somme des valeurs figées (vide si aucune), valeur partielle, pertes non valorisées ;
 * catégorie et cause des pertes, valeurs des catalogues du tenant (VF-98).
 */
public record PertesAgregeesVue(Lieu lieu, Objet objet, BigDecimal portions, Valeur valeur, Classement classement) {

    /** Site et type de repas (vide : perte de la journée). */
    public record Lieu(UUID siteId, Optional<UUID> typeRepasId) {
    }

    /** Nature ({@code METS} ou {@code DENREE}), identifiant et nom retenu. */
    public record Objet(String nature, UUID id, String nom) {
    }

    /** Somme des valeurs, valeur partielle, nombre de pertes sans valeur. */
    public record Valeur(Optional<BigDecimal> somme, boolean estPartielle, int nonValorisees) {
    }

    /** Catégorie et cause (valeurs des catalogues désignés pour la production). */
    public record Classement(UUID categorieId, UUID causeId) {

        public Classement {
            Objects.requireNonNull(categorieId, "categorieId");
            Objects.requireNonNull(causeId, "causeId");
        }
    }

    public PertesAgregeesVue {
        Objects.requireNonNull(lieu, "lieu");
        Objects.requireNonNull(objet, "objet");
        Objects.requireNonNull(portions, "portions");
        Objects.requireNonNull(valeur, "valeur");
        Objects.requireNonNull(classement, "classement");
    }
}
