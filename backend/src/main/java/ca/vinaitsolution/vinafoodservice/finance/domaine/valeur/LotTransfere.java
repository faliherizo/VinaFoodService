package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Part d'un lot dans une ligne de transfert de denrées (VF-58, EF-34 ; ADR 0185) : le lot du site émetteur et sa quantité, avec ce
 * qui le rend traçable — numéro du fournisseur, péremption, jour de congélation. Désigné à l'envoi, seuls le lot et la quantité sont
 * connus ; à l'expédition, l'inventaire rend les lots réellement sortis, caractéristiques comprises.
 */
public record LotTransfere(UUID lot, Tracabilite tracabilite, Quantite quantite) {

    /** Numéro du lot du fournisseur, péremption et jour de congélation, tels qu'à la sortie. */
    public record Tracabilite(Optional<String> numero, Optional<LocalDate> peremption, Optional<LocalDate> congeleLe) {

        public static final Tracabilite INCONNUE = new Tracabilite(Optional.empty(), Optional.empty(), Optional.empty());

        public Tracabilite {
            Objects.requireNonNull(numero, "numero");
            Objects.requireNonNull(peremption, "peremption");
            Objects.requireNonNull(congeleLe, "congeleLe");
        }
    }

    public LotTransfere {
        Objects.requireNonNull(lot, "lot");
        Objects.requireNonNull(tracabilite, "tracabilite");
        Objects.requireNonNull(quantite, "quantite");
        if (quantite.valeur().signum() <= 0) {
            throw new IllegalArgumentException("la part d'un lot est positive");
        }
    }

    /** Lot désigné à l'envoi : sa traçabilité sera celle que l'inventaire rendra à l'expédition. */
    public static LotTransfere designe(UUID lot, Quantite quantite) {
        return new LotTransfere(lot, Tracabilite.INCONNUE, quantite);
    }

    /** La même part, réduite à {@code quantite} (positive). */
    public LotTransfere pour(Quantite reduite) {
        return new LotTransfere(lot, tracabilite, reduite);
    }
}
