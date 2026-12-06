package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Indicateur d'une simulation : {@code code} (COUVERTS, PORTIONS, COUT_TOTAL, COUT_PAR_COUVERT, ACHATS_VALEUR, PERTES_PORTIONS,
 * PERTES_VALEUR), valeurs de référence et du scénario, écart et effet de chaque variation.
 */
public record IndicateurSimuleReponse(String code, BigDecimal reference, BigDecimal scenario, BigDecimal ecart,
                                      List<EffetVariationSimuleeReponse> effets) {
}
