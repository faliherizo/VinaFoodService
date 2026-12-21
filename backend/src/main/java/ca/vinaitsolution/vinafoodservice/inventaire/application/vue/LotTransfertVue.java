package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Lot publié aux transferts intersites (VF-58, ADR 0185) : identifiant, numéro du fournisseur, péremption, jour de congélation et
 * quantité (positive, unité principale) — en stock pour le choix à l'envoi, ou sortie par une jambe de transfert.
 */
public record LotTransfertVue(UUID lot, Optional<String> numero, Optional<LocalDate> peremption, Optional<LocalDate> congeleLe,
                              BigDecimal quantite) {

    public LotTransfertVue {
        Objects.requireNonNull(lot, "lot");
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(peremption, "peremption");
        Objects.requireNonNull(congeleLe, "congeleLe");
        Objects.requireNonNull(quantite, "quantite");
    }
}
