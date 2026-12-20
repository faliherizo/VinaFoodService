package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Ligne d'un avis de livraison (EF-41) : article expédié (code produit du fournisseur), quantité en unités de commande de l'article
 * (ADR 0103 : décimale, au plus trois décimales, 0 à {@value #MAXIMUM}) et, pour une substitution, le code de l'article commandé
 * qu'il remplace ; enfin, ce que le fournisseur annonce de sa traçabilité (lot et péremption, VF-53), proposé à la réception.
 */
public record LigneAvis(CodeProduit code, BigDecimal quantite, Optional<CodeProduit> remplace, Tracabilite tracabilite) {

    public static final int MAXIMUM = 99_999;
    public static final String QUANTITE_INVALIDE = "integration.echanges.avis-quantite-invalide";

    /** Lot et date de péremption annoncés, l'un et l'autre facultatifs. */
    public record Tracabilite(Optional<NumeroLotAnnonce> lot, Optional<LocalDate> peremption) {

        public static final Tracabilite AUCUNE = new Tracabilite(Optional.empty(), Optional.empty());

        public Tracabilite {
            Objects.requireNonNull(lot, "lot");
            Objects.requireNonNull(peremption, "peremption");
        }
    }

    /** Ligne sans traçabilité annoncée. */
    public LigneAvis(CodeProduit code, BigDecimal quantite, Optional<CodeProduit> remplace) {
        this(code, quantite, remplace, Tracabilite.AUCUNE);
    }

    public LigneAvis {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(remplace, "remplace");
        Objects.requireNonNull(tracabilite, "tracabilite");
        if (quantite == null || quantite.signum() < 0 || quantite.compareTo(BigDecimal.valueOf(MAXIMUM)) > 0
                || quantite.stripTrailingZeros().scale() > 3) {
            throw ValidationEchouee.surLeChamp("quantite", QUANTITE_INVALIDE);
        }
    }
}
