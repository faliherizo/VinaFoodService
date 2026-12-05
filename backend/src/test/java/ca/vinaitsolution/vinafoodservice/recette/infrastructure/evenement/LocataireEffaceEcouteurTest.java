package ca.vinaitsolution.vinafoodservice.recette.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.evenement.LocataireEfface;
import ca.vinaitsolution.vinafoodservice.recette.application.commande.gestionnaire.PurgerPhotosTenantGestionnaire;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DimensionsImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.FormatImage;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ImageNormalisee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ReferencePhoto;
import ca.vinaitsolution.vinafoodservice.recette.doublure.StockagePhotosMemoire;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class LocataireEffaceEcouteurTest {

    @Test
    void doitPurgerLesPhotographiesDuTenantEfface() {
        // Arrange
        StockagePhotosMemoire stockage = new StockagePhotosMemoire();
        LocataireId efface = new LocataireId(UUID.randomUUID());
        ReferencePhoto photo = new ReferencePhoto(new RecetteId(UUID.randomUUID()), new PhotoId(UUID.randomUUID()));
        ImageNormalisee image = new ImageNormalisee(FormatImage.PNG, new byte[]{1}, new DimensionsImage(1, 1));
        stockage.deposer(efface, photo, image);
        stockage.deposer(new LocataireId(UUID.randomUUID()), photo, image);

        // Act
        new LocataireEffaceEcouteur(new PurgerPhotosTenantGestionnaire(stockage)).purger(new LocataireEfface(efface));

        // Assert
        assertThat(stockage.lire(efface, photo)).isEmpty();
        assertThat(stockage.nombre()).isEqualTo(1);
    }
}
