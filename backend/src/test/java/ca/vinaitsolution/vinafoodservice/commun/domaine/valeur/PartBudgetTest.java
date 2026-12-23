package ca.vinaitsolution.vinafoodservice.commun.domaine.valeur;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Part du budget lisible par la personne de la requête (ADR 0195) : toujours positive, et rien sans part. */
class PartBudgetTest {

    private static final UUID SIEN = UUID.randomUUID();
    private static final UUID AUTRE = UUID.randomUUID();

    @Test
    void doitVoirTousLesBudgetsAuSiteEntier() {
        // Act
        List<Boolean> vus = List.of(new PartBudget.SiteEntier().voit(SIEN), new PartBudget.SiteEntier().voit(AUTRE));

        // Assert
        assertThat(vus).containsExactly(true, true);
    }

    @Test
    void doitNeVoirQueLesBudgetsDeSonPrestataire() {
        // Act
        List<Boolean> vus = List.of(new PartBudget.DuPrestataire(SIEN).voit(SIEN), new PartBudget.DuPrestataire(SIEN).voit(AUTRE));

        // Assert
        assertThat(vus).containsExactly(true, false);
    }

    @Test
    void doitNeVoirAucunBudgetSansPart() {
        // Act
        List<Boolean> vus = List.of(new PartBudget.Aucune().voit(SIEN), new PartBudget.Aucune().voit(AUTRE));

        // Assert
        assertThat(vus).containsExactly(false, false);
    }

    @Test
    void doitExigerLePrestataireDeSaPart() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new PartBudget.DuPrestataire(null));
    }
}
