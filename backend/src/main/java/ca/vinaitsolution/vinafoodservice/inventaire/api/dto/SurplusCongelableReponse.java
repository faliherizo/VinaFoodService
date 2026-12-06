package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Surplus encore utilisable qu'on peut congeler : mets, portions, portions pas encore congelées, jour du repas, date limite. */
public record SurplusCongelableReponse(UUID id, String nomMets, BigDecimal portions, BigDecimal portionsCongelables, LocalDate jour,
                                       LocalDate utiliserAuPlusTard) {
}
