package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.PurgerPhotosReceptionTenantGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CommandeFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ReceptionFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.StockagePhotosReceptionMemoire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.PhotoNonConformite;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FormatPhoto;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PhotoId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ReceptionId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.evenement.PhotosReceptionLocataireEffaceEcouteur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.proprietes.ProprietesPhotosReception;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.adaptateur.StockageBinairesFichiersAdaptateur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.adaptateur.StockageBinairesObjetAdaptateur;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.evenement.LocataireEfface;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Câblage du stockage des photos de non-conformité et purge du tenant détruit (VF-91, ADR 0203, 0017). */
class ReceptionCompleteConfigurationTest {

    @Test
    void doitRetenirLeStockageConfigureEtExigerUnSeauPourLeStockageObjet() {
        // Arrange
        ProprietesPhotosReception.Objet seau = new ProprietesPhotosReception.Objet("photos", "ca-central-1", "http://localhost:9000");
        ProprietesPhotosReception.Objet aws = new ProprietesPhotosReception.Objet("photos", "ca-central-1", " ");
        List<ProprietesPhotosReception> reglages = List.of(new ProprietesPhotosReception(ProprietesPhotosReception.Stockage.FICHIERS,
                Path.of("target", "photos-reception-essai"), null), new ProprietesPhotosReception(ProprietesPhotosReception.Stockage.OBJET,
                null, seau));

        // Act
        List<?> stockages = reglages.stream().map(ConfigurationReceptionComplete::binaires).toList();

        // Assert
        assertThat(stockages).hasExactlyElementsOfTypes(StockageBinairesFichiersAdaptateur.class, StockageBinairesObjetAdaptateur.class);
        assertThat(seau.pointAccesDeclare()).isPresent();
        assertThat(aws.pointAccesDeclare()).isEmpty();
        assertThat(new ProprietesPhotosReception.Objet("photos", "ca-central-1", null).pointAccesDeclare()).isEmpty();
        assertThat(ConfigurationReceptionComplete.clientS3(aws).serviceName()).isEqualTo("s3");
        assertThat(new ConfigurationReceptionComplete().stockagePhotosReception(reglages.getFirst())).isNotNull();
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesPhotosReception(ProprietesPhotosReception.Stockage.OBJET,
                null, null));
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesPhotosReception(ProprietesPhotosReception.Stockage.OBJET,
                null, new ProprietesPhotosReception.Objet(null, "ca-central-1", null)));
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesPhotosReception(ProprietesPhotosReception.Stockage.OBJET,
                null, new ProprietesPhotosReception.Objet(" ", "ca-central-1", null)));
    }

    @Test
    void doitPurgerLesPhotosDuTenantDetruit() {
        // Arrange
        StockagePhotosReceptionMemoire stockage = new StockagePhotosReceptionMemoire();
        LocataireId detruit = new LocataireId(UUID.randomUUID());
        PhotoNonConformite photo = new PhotoNonConformite(new PhotoId(UUID.randomUUID()), detruit, new ReceptionId(UUID.randomUUID()),
                CommandeFabrique.LAIT, new PhotoNonConformite.Fichier(FormatPhoto.PNG, 1, "e"),
                new Acte(CommandeFabrique.CHEF, ReceptionFabrique.RECUE));
        stockage.deposer(photo, new byte[] {1});
        PhotosReceptionLocataireEffaceEcouteur ecouteur = new PhotosReceptionLocataireEffaceEcouteur(
                new PurgerPhotosReceptionTenantGestionnaire(stockage));

        // Act
        ecouteur.purger(new LocataireEfface(detruit));

        // Assert
        assertThat(stockage.lire(photo)).isEmpty();
    }
}
