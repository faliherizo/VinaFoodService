package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Prix de référence d'un article à la date de livraison : son montant par unité de commande, sa provenance et, pour un prix convenu
 * au contrat, la tolérance en pourcentage négociée (qui prime alors sur celle du tenant).
 */
public record PrixReference(BigDecimal prix, SourcePrixConvenu source, Optional<BigDecimal> tolerancePourcentage) {

    public PrixReference {
        Objects.requireNonNull(prix, "prix");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(tolerancePourcentage, "tolerancePourcentage");
    }
}
