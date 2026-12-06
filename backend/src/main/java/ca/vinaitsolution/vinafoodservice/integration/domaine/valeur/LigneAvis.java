package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Ligne d'un avis de livraison (EF-41) : article expédié (code produit du fournisseur), quantité en unités de commande de l'article
 * (ADR 0103 : décimale, au plus trois décimales, 0 à {@value #MAXIMUM}) et, pour une substitution, le code de l'article commandé
 * qu'il remplace.
 */
public record LigneAvis(CodeProduit code, BigDecimal quantite, Optional<CodeProduit> remplace) {

    public static final int MAXIMUM = 99_999;
    public static final String QUANTITE_INVALIDE = "integration.echanges.avis-quantite-invalide";

    public LigneAvis {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(remplace, "remplace");
        if (quantite == null || quantite.signum() < 0 || quantite.compareTo(BigDecimal.valueOf(MAXIMUM)) > 0
                || quantite.stripTrailingZeros().scale() > 3) {
            throw ValidationEchouee.surLeChamp("quantite", QUANTITE_INVALIDE);
        }
    }
}
