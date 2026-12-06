package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/** Quantité restante d'un lot (somme de ses imputations), avec ce qui ordonne sa consommation : péremption, puis création. */
public record SoldeLot(LotId lot, Optional<LocalDate> peremption, Instant creeLe, BigDecimal restant) {

    public SoldeLot {
        Objects.requireNonNull(lot, "lot");
        Objects.requireNonNull(peremption, "peremption");
        Objects.requireNonNull(creeLe, "creeLe");
        Objects.requireNonNull(restant, "restant");
    }
}
