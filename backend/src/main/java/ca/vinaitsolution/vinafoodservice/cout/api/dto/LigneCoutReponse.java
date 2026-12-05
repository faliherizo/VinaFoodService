package ca.vinaitsolution.vinafoodservice.cout.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Ligne du coût d'une recette : rang, denrée (nom {@code null} si le catalogue ne la connaît plus), quantité et unité principale
 * ({@code null} si inconvertible), coût au cent, ou cause de l'absence de coût ({@code SANS_PRIX}, {@code SANS_CONVERSION}),
 * offre retenue ({@code null} sans offre).
 */
public record LigneCoutReponse(int rang, UUID denreeId, String denree, BigDecimal quantite, UUID uniteId, BigDecimal cout, String cause,
                               OffreRetenueReponse offre) {
}
