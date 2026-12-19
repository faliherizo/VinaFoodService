package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Surplus qu'on peut encore congeler : mets, jour du repas, portions congelables. */
public record SurplusCongelablePaquetReponse(UUID surplusId, String nomMets, LocalDate jour, BigDecimal portions) {
}
