package ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du stockage de binaires (VF-41, ADR 0169), exécuté contre les fichiers et contre un serveur compatible S3 (LSP). */
public interface StockageBinairesContrat {

    StockageBinaires stockage();

    @Test
    default void doitDeposerRelireEtRemplacerUnBinaire() {
        // Arrange
        String cle = "essai/" + UUID.randomUUID() + "/piece";
        stockage().deposer(cle, new byte[] {1, 2, 3}, "application/pdf");

        // Act
        stockage().deposer(cle, new byte[] {4, 5}, "application/pdf");

        // Assert
        assertThat(stockage().lire(cle)).hasValueSatisfying(octets -> assertThat(octets).containsExactly(4, 5));
        assertThat(stockage().lire("essai/" + UUID.randomUUID() + "/absente")).isEmpty();
    }

    @Test
    default void doitRetirerToutUnPrefixeSansToucherAuxAutres() {
        // Arrange
        String prefixe = "essai/" + UUID.randomUUID() + "/";
        String autre = "essai/" + UUID.randomUUID() + "/piece";
        stockage().deposer(prefixe + "a/1", new byte[] {1}, "image/png");
        stockage().deposer(prefixe + "b/2", new byte[] {2}, "image/jpeg");
        stockage().deposer(autre, new byte[] {3}, "image/png");
        stockage().retirerPrefixe("essai/" + UUID.randomUUID() + "/");

        // Act
        stockage().retirerPrefixe(prefixe);

        // Assert
        assertThat(stockage().lire(prefixe + "a/1")).isEmpty();
        assertThat(stockage().lire(prefixe + "b/2")).isEmpty();
        assertThat(stockage().lire(autre)).isPresent();
    }
}
