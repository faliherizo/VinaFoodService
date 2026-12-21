package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Lot d'une denrée vu des transferts (VF-58, ADR 0185) : identifiant, numéro du fournisseur, péremption, jour de congélation et
 * quantité — restante au site pour le choix à l'envoi, ou sortie par l'expédition.
 */
public record LotStockVue(UUID lot, Optional<String> numero, Optional<LocalDate> peremption, Optional<LocalDate> congeleLe,
                          BigDecimal quantite) {

    public LotStockVue {
        Objects.requireNonNull(lot, "lot");
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(peremption, "peremption");
        Objects.requireNonNull(congeleLe, "congeleLe");
        Objects.requireNonNull(quantite, "quantite");
    }
}
