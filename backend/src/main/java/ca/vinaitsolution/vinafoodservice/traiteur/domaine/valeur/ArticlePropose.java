package ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Article de la proposition du chef : un mets (portions, sans unité) ou une denrée (quantité dans son unité principale). Le nom est
 * retenu tel qu'au moment de l'acceptation.
 */
public record ArticlePropose(NatureArticle nature, UUID objetId, String nom, BigDecimal quantite, Optional<UUID> uniteId) {

    public static final BigDecimal QUANTITE_MAX = BigDecimal.valueOf(100_000);

    public ArticlePropose {
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(objetId, "objetId");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(uniteId, "uniteId");
        if (!estQuantiteAdmise(quantite)) {
            throw new IllegalArgumentException("Quantité hors bornes");
        }
        if ((nature == NatureArticle.DENREE) != uniteId.isPresent()) {
            throw new IllegalArgumentException("Une denrée seule porte une unité");
        }
    }

    /** Quantité strictement positive, au plus {@code QUANTITE_MAX}. */
    public static boolean estQuantiteAdmise(BigDecimal quantite) {
        return quantite != null && quantite.signum() > 0 && quantite.compareTo(QUANTITE_MAX) <= 0;
    }
}
