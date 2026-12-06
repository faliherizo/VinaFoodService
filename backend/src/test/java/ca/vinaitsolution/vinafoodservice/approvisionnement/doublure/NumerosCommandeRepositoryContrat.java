package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.NumerosCommandeRepository;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du compteur des numéros de commande (LSP) : 1, 2, 3… par tenant et par année, indépendants entre eux. */
public interface NumerosCommandeRepositoryContrat {

    NumerosCommandeRepository numeros();

    @Test
    default void doitNumeroterSuccessivementDansLAnnee() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        numeros().prochain(locataire, 2026);

        // Act
        int second = numeros().prochain(locataire, 2026);

        // Assert
        assertThat(second).isEqualTo(2);
    }

    @Test
    default void doitRecommencerChaqueAnneeEtChaqueTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        numeros().prochain(locataire, 2026);

        // Act
        int nouvelleAnnee = numeros().prochain(locataire, 2027);

        // Assert
        assertThat(nouvelleAnnee).isEqualTo(1);
        assertThat(numeros().prochain(new LocataireId(UUID.randomUUID()), 2026)).isEqualTo(1);
    }
}
