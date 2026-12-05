package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.port.StockagePhotos;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DimensionsImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.FormatImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ImageNormalisee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

/** Contrat du stockage des photographies (ADR 0117), exécuté contre la mémoire, les fichiers et le stockage objet (LSP). */
public interface StockagePhotosContrat {

    StockagePhotos stockage();

    private static ReferencePhoto reference() {
        return new ReferencePhoto(new RecetteId(UUID.randomUUID()), new PhotoId(UUID.randomUUID()));
    }

    private static ImageNormalisee image(int... valeurs) {
        byte[] octets = new byte[valeurs.length];
        for (int i = 0; i < valeurs.length; i++) {
            octets[i] = (byte) valeurs[i];
        }
        return new ImageNormalisee(FormatImage.PNG, octets, new DimensionsImage(1, 1));
    }

    @Test
    default void doitRelireLeBinaireDepose() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ReferencePhoto photo = reference();
        stockage().deposer(locataire, photo, image(1, 2, 3));

        // Act
        Optional<byte[]> lu = stockage().lire(locataire, photo);

        // Assert
        assertThat(lu).hasValueSatisfying(octets -> assertThat(octets).containsExactly(1, 2, 3));
    }

    @Test
    default void doitRemplacerUnBinaireDejaDepose() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ReferencePhoto photo = reference();
        stockage().deposer(locataire, photo, image(1));

        // Act
        stockage().deposer(locataire, photo, image(2, 2));

        // Assert
        assertThat(stockage().lire(locataire, photo)).hasValueSatisfying(octets -> assertThat(octets).containsExactly(2, 2));
    }

    @Test
    default void doitNeRienLirePourUnBinaireJamaisDepose() {
        // Act
        Optional<byte[]> lu = stockage().lire(new LocataireId(UUID.randomUUID()), reference());

        // Assert
        assertThat(lu).isEmpty();
    }

    @Test
    default void doitNeRienLireDUnAutreTenantSousLesMemesIdentifiants() {
        // Arrange
        ReferencePhoto photo = reference();
        stockage().deposer(new LocataireId(UUID.randomUUID()), photo, image(1));

        // Act
        Optional<byte[]> lu = stockage().lire(new LocataireId(UUID.randomUUID()), photo);

        // Assert
        assertThat(lu).isEmpty();
    }

    @Test
    default void doitRetirerUnBinaire() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ReferencePhoto photo = reference();
        stockage().deposer(locataire, photo, image(1));

        // Act
        stockage().retirer(locataire, photo);

        // Assert
        assertThat(stockage().lire(locataire, photo)).isEmpty();
    }

    @Test
    default void doitRetirerSansErreurUnBinaireAbsent() {
        // Act & Assert
        assertThatNoException().isThrownBy(() -> stockage().retirer(new LocataireId(UUID.randomUUID()), reference()));
    }

    @Test
    default void doitRetirerTousLesBinairesDuSeulTenantDetruit() {
        // Arrange
        LocataireId detruit = new LocataireId(UUID.randomUUID());
        LocataireId voisin = new LocataireId(UUID.randomUUID());
        ReferencePhoto premiere = reference();
        ReferencePhoto seconde = reference();
        stockage().deposer(detruit, premiere, image(1));
        stockage().deposer(detruit, seconde, image(2));
        stockage().deposer(voisin, premiere, image(3));

        // Act
        stockage().retirerTout(detruit);

        // Assert
        assertThat(stockage().lire(detruit, premiere)).isEmpty();
        assertThat(stockage().lire(detruit, seconde)).isEmpty();
        assertThat(stockage().lire(voisin, premiere)).isPresent();
    }

    @Test
    default void doitRetirerSansErreurLesBinairesDUnTenantQuiNEnAAucun() {
        // Act & Assert
        assertThatNoException().isThrownBy(() -> stockage().retirerTout(new LocataireId(UUID.randomUUID())));
    }
}
