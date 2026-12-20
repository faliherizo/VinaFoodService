package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** Taux de change du référentiel : devise, date d'effet, taux vers la devise de tenue, source, auteur et instant de l'ajout. */
public record TauxChangeVue(UUID id, String devise, LocalDate dateEffet, BigDecimal taux, String source, String ajoutePar,
                            Instant ajouteLe) {
}
