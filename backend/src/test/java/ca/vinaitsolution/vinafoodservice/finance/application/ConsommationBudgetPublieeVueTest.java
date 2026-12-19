package ca.vinaitsolution.vinafoodservice.finance.application;

import ca.vinaitsolution.vinafoodservice.finance.application.vue.ConsommationBudgetPublieeVue;
import org.assertj.core.api.Assertions;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Vue publiée de la consommation d'un budget (VF-41) : chaque donnée est exigée. */
class ConsommationBudgetPublieeVueTest {

    @Test
    void doitExigerChaqueDonnee() {
        // Arrange
        BigDecimal un = BigDecimal.ONE;
        ConsommationBudgetPublieeVue.Montants montants = new ConsommationBudgetPublieeVue.Montants(un, un, un, un, un);

        List<ThrowingCallable> donnees = List.of(
                () -> new ConsommationBudgetPublieeVue(null, UUID.randomUUID(), 2026, montants, Optional.empty()),
                () -> new ConsommationBudgetPublieeVue(UUID.randomUUID(), null, 2026, montants, Optional.empty()),
                () -> new ConsommationBudgetPublieeVue(UUID.randomUUID(), UUID.randomUUID(), 2026, null, Optional.empty()),
                () -> new ConsommationBudgetPublieeVue(UUID.randomUUID(), UUID.randomUUID(), 2026, montants, null),
                () -> new ConsommationBudgetPublieeVue.Montants(null, un, un, un, un),
                () -> new ConsommationBudgetPublieeVue.Montants(un, null, un, un, un),
                () -> new ConsommationBudgetPublieeVue.Montants(un, un, null, un, un),
                () -> new ConsommationBudgetPublieeVue.Montants(un, un, un, null, un),
                () -> new ConsommationBudgetPublieeVue.Montants(un, un, un, un, null));

        // Act
        List<Throwable> refus = donnees.stream().map(Assertions::catchThrowable).toList();

        // Assert
        assertThat(refus).hasSize(9).allMatch(NullPointerException.class::isInstance);
    }
}
