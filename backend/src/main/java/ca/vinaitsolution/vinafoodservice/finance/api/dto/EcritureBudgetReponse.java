package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Écriture du journal, immuable : site, date d'effet, nature, montant signé, source et référence du fait. */
public record EcritureBudgetReponse(UUID id, UUID siteId, String siteNom, LocalDate date, String nature, BigDecimal montant, String devise,
                                    String source, String reference, Instant inscriteLe) {
}
