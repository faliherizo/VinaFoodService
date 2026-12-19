package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Surplus au congélateur : inscription, nom, portions restantes, date limite et lieu. */
public record SurplusCongelePaquetReponse(UUID congelationId, String nom, BigDecimal restantes, LocalDate utiliserAuPlusTard,
                                          String nomLieu) {
}
