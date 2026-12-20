package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Tolérance d'écart (pourcentage, montant), seuil de double contrôle (absent : aucun), canaux de réponse admis ({@code ACHETEUR},
 * {@code FOURNISSEUR} ou {@code LES_DEUX}) et version des paramètres de contrôle.
 */
public record ParametresControleVue(BigDecimal tolerancePourcentage, BigDecimal toleranceMontant, Optional<BigDecimal> seuilDoubleControle,
                                    String reponseDemandes, long version) {
}
