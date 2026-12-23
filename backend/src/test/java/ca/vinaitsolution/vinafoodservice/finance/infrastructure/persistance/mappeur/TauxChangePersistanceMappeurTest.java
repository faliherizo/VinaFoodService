package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/** Taux de change rendus par la liste (VF-44) : zéros de remplissage retirés, jamais en notation exponentielle. */
class TauxChangePersistanceMappeurTest {

    @Test
    void doitRetirerLesZerosDeRemplissageDUnTauxDecimal() {
        // Act
        BigDecimal taux = TauxChangePersistanceMappeur.sansZerosInutiles(new BigDecimal("1.3500000000"));

        // Assert
        assertThat(taux.toPlainString()).isEqualTo("1.35");
        assertThat(taux.toString()).isEqualTo("1.35");
    }

    @Test
    void doitRendreUnTauxRondSansNotationExponentielle() {
        // Act
        BigDecimal taux = TauxChangePersistanceMappeur.sansZerosInutiles(new BigDecimal("10.0000000000"));

        // Assert
        assertThat(taux.toString()).isEqualTo("10");
    }
}
