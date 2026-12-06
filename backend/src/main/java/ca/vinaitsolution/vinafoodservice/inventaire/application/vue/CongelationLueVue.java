package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeProduitCongele;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Inscription du registre de congélation telle que lue, avec ce qui reste au congélateur (EF-44). */
public record CongelationLueVue(UUID id, Produit produit, Quantites quantites, Conservation conservation, Emplacement emplacement,
                                Trace trace) {

    /** Produit congelé : type, nom figé, denrée et lot congelé, ou surplus d'origine. */
    public record Produit(TypeProduitCongele type, String nom, Optional<UUID> denreeId, Optional<UUID> lotId, Optional<String> numeroLot,
                          Optional<UUID> surplusId) {
    }

    /** Quantité congelée, quantité restante, unité (vide : portions). */
    public record Quantites(BigDecimal congelee, BigDecimal restante, Optional<UUID> uniteId) {
    }

    /** Jour de congélation, durée de conservation (valeur et code), date limite calculée. */
    public record Conservation(LocalDate congeleLe, UUID dureeId, String dureeCode, LocalDate utiliserAuPlusTard) {
    }

    /** Lieu de stockage, son nom figé, précision. */
    public record Emplacement(UUID lieuId, String nomLieu, Optional<String> precision) {
    }

    /** Auteur (sujet) et instant de l'inscription. */
    public record Trace(String auteur, Instant enregistreLe) {
    }
}
