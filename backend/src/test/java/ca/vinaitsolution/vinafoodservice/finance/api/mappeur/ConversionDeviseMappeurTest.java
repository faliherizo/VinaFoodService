package ca.vinaitsolution.vinafoodservice.finance.api.mappeur;

import ca.vinaitsolution.vinafoodservice.finance.api.dto.CompteAPayerReponse;
import ca.vinaitsolution.vinafoodservice.finance.api.dto.ConversionDeviseReponse;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CompteAPayerVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ConversionVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.EcritureVue;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/** Conversion d'une facture étrangère publiée par l'API (EF-51, ADR 0104, 0172) ; absente dans la devise de tenue. */
class ConversionDeviseMappeurTest {

    private static final LocalDate JOUR = LocalDate.of(2026, 12, 3);

    private static CompteAPayerVue facture(Optional<ConversionVue> conversion) {
        return new CompteAPayerVue(UUID.randomUUID(), new CompteAPayerVue.Piece("F-1", JOUR, "Fournisseur Nord"),
                new EcritureVue.Lieu(UUID.randomUUID(), "Camp Lac-Vert"), new BigDecimal("137.50"), new BigDecimal("37.50"), "CAD",
                conversion);
    }

    @Test
    void doitPublierLaDeviseLeMontantDOrigineLeTauxEtSaDateDEffet() {
        // Arrange
        ConversionVue conversion = new ConversionVue("USD", new BigDecimal("100.00"), new BigDecimal("1.375"), JOUR.minusDays(2));
        List<CompteAPayerVue> factures = Stream.of(Optional.of(conversion), Optional.<ConversionVue>empty())
                .map(ConversionDeviseMappeurTest::facture).toList();

        // Act
        List<CompteAPayerReponse> reponses = factures.stream().map(BudgetsApiMappeur::compteAPayer).toList();

        // Assert
        assertThat(reponses).extracting(CompteAPayerReponse::conversion).containsExactly(
                new ConversionDeviseReponse("USD", new BigDecimal("100.00"), new BigDecimal("1.375"), JOUR.minusDays(2)), null);
        assertThat(reponses).extracting(CompteAPayerReponse::solde).containsOnly(new BigDecimal("100.00"));
    }
}
