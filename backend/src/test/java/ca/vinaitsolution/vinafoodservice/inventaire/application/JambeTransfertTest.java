package ca.vinaitsolution.vinafoodservice.inventaire.application;

import ca.vinaitsolution.vinafoodservice.inventaire.application.port.TransfertsInventaire;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.CHEF;
import static ca.vinaitsolution.vinafoodservice.inventaire.domaine.InventaireFabrique.LE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Une jambe de transfert porte de 1 à {@link TransfertsInventaire#LIGNES_MAX} lignes (VF-23, ADR 0134) : borne du port. */
class JambeTransfertTest {

    private static final TransfertsInventaire.LigneJambe LIGNE =
            new TransfertsInventaire.LigneJambe(UUID.randomUUID(), BigDecimal.ONE, Optional.empty());

    @Test
    void doitRefuserUneJambeSansLigne() {
        // Arrange
        List<TransfertsInventaire.LigneJambe> aucune = List.of();

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> jambe(aucune));
    }

    @Test
    void doitRefuserUneJambeAuDelaDuMaximum() {
        // Arrange
        List<TransfertsInventaire.LigneJambe> tropNombreuses = Collections.nCopies(TransfertsInventaire.LIGNES_MAX + 1, LIGNE);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> jambe(tropNombreuses));
    }

    @Test
    void doitAccepterLeMaximumDeLignes() {
        // Arrange
        List<TransfertsInventaire.LigneJambe> maximum = Collections.nCopies(TransfertsInventaire.LIGNES_MAX, LIGNE);

        // Act
        TransfertsInventaire.Jambe jambe = jambe(maximum);

        // Assert
        assertThat(jambe.lignes()).hasSize(TransfertsInventaire.LIGNES_MAX);
    }

    private static TransfertsInventaire.Jambe jambe(List<TransfertsInventaire.LigneJambe> lignes) {
        return new TransfertsInventaire.Jambe(UUID.randomUUID().toString(), UUID.randomUUID(), CHEF, LE, lignes);
    }
}
