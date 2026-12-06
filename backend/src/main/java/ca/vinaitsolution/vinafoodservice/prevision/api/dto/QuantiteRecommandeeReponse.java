package ca.vinaitsolution.vinafoodservice.prevision.api.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Quantité recommandée d'un mets, en portions entières (EF-25) : intervalle, part du mets (en %), stratégie, repli (parts égales ou
 * consommation insuffisamment observée) et facteurs ({@code FREQUENTATION}, {@code POPULARITE}, {@code CONSOMMATION},
 * {@code SURPLUS}) dont les effets s'additionnent en la quantité (EF-64).
 */
public record QuantiteRecommandeeReponse(int portions, int minimum, int maximum, BigDecimal part, String strategie, boolean repli,
                                         List<FacteurQuantiteReponse> facteurs) {
}
