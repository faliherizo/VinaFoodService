package ca.vinaitsolution.vinafoodservice.approvisionnement.application;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.DocumentBonVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.SortEnvoiVue;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Vues de l'approvisionnement : le bon rendu protège ses octets et se compare par contenu ; le sort d'un envoi garde ses bornes. */
class VuesApprovisionnementTest {

    private static final UUID COMMANDE = UUID.randomUUID();
    private static final Instant LE = Instant.parse("2026-12-07T14:00:00Z");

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

    @Test
    void doitDecrireLeSortDUnEnvoiParLApi() {
        // Act
        SortEnvoiVue sort = new SortEnvoiVue(COMMANDE, SortEnvoiVue.API, 2, LE);

        // Assert
        assertThat(sort.canal()).isEqualTo("API");
        assertThat(sort.avenant()).isEqualTo(2);
    }

    @Test
    void doitRefuserLeSortDUnCanalInconnu() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new SortEnvoiVue(COMMANDE, "TELECOPIE", 0, LE))
                .withMessage("Canal d'envoi inconnu");
    }

    @Test
    void doitRefuserLeSortDUnAvenantNegatif() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new SortEnvoiVue(COMMANDE, SortEnvoiVue.COURRIEL, -1, LE))
                .withMessage("Avenant négatif");
    }
}
