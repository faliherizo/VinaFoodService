package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/**
 * Prix de référence d'un article à la date de livraison : son montant par unité de commande, sa provenance et, pour un prix convenu
 * au contrat, la tolérance en pourcentage négociée (qui prime alors sur celle du tenant) et le numéro du contrat qui le fixe (facteur
 * publié des anomalies « prix facturé hors prix convenu », VF-60).
 */
public record PrixReference(BigDecimal prix, SourcePrixConvenu source, Optional<BigDecimal> tolerancePourcentage, Optional<String> accord) {

    public PrixReference {
        Objects.requireNonNull(prix, "prix");
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(tolerancePourcentage, "tolerancePourcentage");
        Objects.requireNonNull(accord, "accord");
    }

    /** Prix de référence dont le contrat n'est pas nommé (prix de la liste, ou lecture qui ne le connaît pas). */
    public PrixReference(BigDecimal prix, SourcePrixConvenu source, Optional<BigDecimal> tolerancePourcentage) {
        this(prix, source, tolerancePourcentage, Optional.empty());
    }

    /** Prix convenu au contrat d'approvisionnement (et non prix de la liste) ? */
    public boolean estConvenu() {
        return source == SourcePrixConvenu.CONTRAT;
    }
}
