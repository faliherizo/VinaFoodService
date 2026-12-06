package ca.vinaitsolution.vinafoodservice.approvisionnement.application;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.DocumentBonVue;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Vues de l'approvisionnement : le bon rendu protège ses octets et se compare par contenu. */
class VuesApprovisionnementTest {

    @Test
    void doitCopierLesOctetsRecusALaConstruction() {
        // Arrange
        byte[] octets = {1, 2, 3};
        DocumentBonVue document = new DocumentBonVue("C-2026-0001", octets);

        // Act
        octets[0] = 9;

        // Assert
        assertThat(document.contenu()).containsExactly(1, 2, 3);
    }

    @Test
    void doitRendreUneCopieDesOctetsALaLecture() {
        // Arrange
        DocumentBonVue document = new DocumentBonVue("C-2026-0001", new byte[] {1, 2, 3});

        // Act
        document.contenu()[1] = 9;

        // Assert
        assertThat(document.contenu()).containsExactly(1, 2, 3);
    }

    @Test
    void doitTaireLesOctetsDuBonDansSaRepresentation() {
        // Arrange
        DocumentBonVue document = new DocumentBonVue("C-2026-0001", new byte[] {1, 2, 3});

        // Act
        String representation = document.toString();

        // Assert
        assertThat(representation).isEqualTo("DocumentBonVue[C-2026-0001, 3 octets]");
    }

    @Test
    void doitComparerDeuxBonsParNumeroEtContenu() {
        // Arrange
        DocumentBonVue document = new DocumentBonVue("C-2026-0001", new byte[] {1, 2});

        // Act
        DocumentBonVue pareil = new DocumentBonVue("C-2026-0001", new byte[] {1, 2});

        // Assert
        assertThat(document).isEqualTo(pareil).hasSameHashCodeAs(pareil)
                .isNotEqualTo(new DocumentBonVue("C-2026-0002", new byte[] {1, 2}))
                .isNotEqualTo(new DocumentBonVue("C-2026-0001", new byte[] {1, 3}))
                .isNotEqualTo("C-2026-0001");
        assertThat(document.hashCode()).isNotEqualTo(new DocumentBonVue("C-2026-0001", new byte[] {2, 1}).hashCode());
    }

    @Test
    void doitExigerUnNumero() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new DocumentBonVue(null, new byte[0]));
    }
}
