package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.StockagePhotosReception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.PhotoNonConformite;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FormatPhoto;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ReceptionId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du stockage des photos de non-conformité (VF-91, ADR 0203), exécuté contre la doublure et contre l'adaptateur du stockage de
 * binaires : relue telle que déposée, absente si rien n'est déposé, retirée avec tout son tenant et seulement lui.
 */
public interface StockagePhotosReceptionContrat {

    StockagePhotosReception stockage();

    private static PhotoNonConformite photo(LocataireId locataire) {
        return new PhotoNonConformite(new PhotoId(UUID.randomUUID()), locataire, new ReceptionId(UUID.randomUUID()), CommandeFabrique.LAIT,
                new PhotoNonConformite.Fichier(FormatPhoto.PNG, 3, "e"), new Acte(CommandeFabrique.CHEF, ReceptionFabrique.RECUE));
    }

    @Test
    default void doitRelireLaPhotoTelleQueDeposee() {
        // Arrange
        PhotoNonConformite photo = photo(new LocataireId(UUID.randomUUID()));

        // Act
        stockage().deposer(photo, new byte[] {1, 2, 3});

        // Assert
        assertThat(stockage().lire(photo)).hasValueSatisfying(octets -> assertThat(octets).containsExactly(1, 2, 3));
    }

    @Test
    default void doitNeRienLirePourUnePhotoNonDeposee() {
        // Act & Assert
        assertThat(stockage().lire(photo(new LocataireId(UUID.randomUUID())))).isEmpty();
    }

    @Test
    default void doitRetirerToutesLesPhotosDuTenantEtSeulementLui() {
        // Arrange
        LocataireId detruit = new LocataireId(UUID.randomUUID());
        PhotoNonConformite premiere = photo(detruit);
        PhotoNonConformite seconde = photo(detruit);
        PhotoNonConformite gardee = photo(new LocataireId(UUID.randomUUID()));
        stockage().deposer(premiere, new byte[] {1});
        stockage().deposer(seconde, new byte[] {2});
        stockage().deposer(gardee, new byte[] {3});

        // Act
        stockage().retirerTout(detruit);

        // Assert
        assertThat(stockage().lire(premiere)).isEmpty();
        assertThat(stockage().lire(seconde)).isEmpty();
        assertThat(stockage().lire(gardee)).isPresent();
    }
}
