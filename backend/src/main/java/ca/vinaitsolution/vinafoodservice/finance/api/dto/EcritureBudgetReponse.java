package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Écriture du journal, immuable : site, date d'effet, nature, montant signé dans la devise de tenue, source et référence du fait ;
 * conversion de la facture étrangère qui l'a fait naître (absente sinon).
 */
public record EcritureBudgetReponse(UUID id, UUID siteId, String siteNom, LocalDate date, String nature, BigDecimal montant, String devise,
                                    String source, String reference, Instant inscriteLe, ConversionDeviseReponse conversion) {
}
