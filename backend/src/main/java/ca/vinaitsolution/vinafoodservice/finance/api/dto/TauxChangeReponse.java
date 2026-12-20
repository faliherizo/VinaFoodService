package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Taux de change du référentiel : devise, date d'effet, taux vers la devise de tenue, source (SAISIE, COMPTABLE) et ajout. */
public record TauxChangeReponse(UUID id, String devise, LocalDate dateEffet, BigDecimal taux, String source, String ajoutePar,
                                Instant ajouteLe) {
}
