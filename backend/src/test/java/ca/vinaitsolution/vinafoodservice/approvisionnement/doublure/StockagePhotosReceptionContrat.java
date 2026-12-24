package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StockagePhotosReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BinairePhotoVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du stockage des photos de non-conformité (VF-91, ADR 0203), exécuté contre la doublure et contre l'adaptateur du stockage de
 * binaires : relue telle que déposée, absente si rien n'est déposé, retirée seule après un échec d'inscription, retirée avec tout son
 * tenant et seulement lui.
 */
public interface StockagePhotosReceptionContrat {

    StockagePhotosReception stockage();

    private static BinairePhotoVue photo(UUID locataire) {
        return new BinairePhotoVue(locataire, UUID.randomUUID(), UUID.randomUUID(), "image/png");
    }

    @Test
    default void doitRelireLaPhotoTelleQueDeposee() {
        // Arrange
        BinairePhotoVue photo = photo(UUID.randomUUID());

        // Act
        stockage().deposer(photo, new byte[] {1, 2, 3});

        // Assert
        assertThat(stockage().lire(photo)).hasValueSatisfying(octets -> assertThat(octets).containsExactly(1, 2, 3));
    }

    @Test
    default void doitNeRienLirePourUnePhotoNonDeposee() {
        // Arrange
        BinairePhotoVue photo = photo(UUID.randomUUID());

        // Act
        Optional<byte[]> lu = stockage().lire(photo);

        // Assert
        assertThat(lu).isEmpty();
    }

    @Test
    default void doitRetirerLaSeulePhotoDesignee() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        BinairePhotoVue orpheline = photo(locataire);
        BinairePhotoVue voisine = new BinairePhotoVue(locataire, orpheline.reception(), UUID.randomUUID(), "image/png");
        stockage().deposer(orpheline, new byte[] {1});
        stockage().deposer(voisine, new byte[] {2});

        // Act
        stockage().retirer(orpheline);

        // Assert
        assertThat(stockage().lire(orpheline)).isEmpty();
        assertThat(stockage().lire(voisine)).isPresent();
    }

    @Test
    default void doitRetirerToutesLesPhotosDuTenantEtSeulementLui() {
        // Arrange
        UUID detruit = UUID.randomUUID();
        BinairePhotoVue premiere = photo(detruit);
        BinairePhotoVue seconde = photo(detruit);
        BinairePhotoVue gardee = photo(UUID.randomUUID());
        stockage().deposer(premiere, new byte[] {1});
        stockage().deposer(seconde, new byte[] {2});
        stockage().deposer(gardee, new byte[] {3});

        // Act
        stockage().retirerTout(new LocataireId(detruit));

        // Assert
        assertThat(stockage().lire(premiere)).isEmpty();
        assertThat(stockage().lire(seconde)).isEmpty();
        assertThat(stockage().lire(gardee)).isPresent();
    }
}
