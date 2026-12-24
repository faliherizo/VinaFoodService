package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.config;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire.PurgerPhotosReceptionTenantGestionnaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BinairePhotoVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.StockagePhotosReceptionMemoire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.evenement.PhotosReceptionLocataireEffaceEcouteur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.proprietes.ProprietesPhotosReception;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.StockageBinaires;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.adaptateur.StockageBinairesFichiersAdaptateur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.stockage.adaptateur.StockageBinairesObjetAdaptateur;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.evenement.LocataireEfface;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Câblage du stockage des photos de non-conformité et purge du tenant détruit (VF-91, ADR 0203, 0017). */
class ReceptionCompleteConfigurationTest {

    private static final ProprietesPhotosReception.Objet SEAU = new ProprietesPhotosReception.Objet("photos", "ca-central-1",
            "http://localhost:9000");

    @Test
    void doitStockerEnFichiersQuandLaConfigurationLeDemande() {
        // Arrange
        ProprietesPhotosReception fichiers = new ProprietesPhotosReception(ProprietesPhotosReception.Stockage.FICHIERS,
                Path.of("target", "photos-reception-essai"), null);

        // Act
        StockageBinaires stockage = ConfigurationReceptionComplete.binaires(fichiers);

        // Assert
        assertThat(stockage).isInstanceOf(StockageBinairesFichiersAdaptateur.class);
        assertThat(new ConfigurationReceptionComplete().stockagePhotosReception(fichiers)).isNotNull();
    }

    @Test
    void doitStockerEnObjetsQuandLaConfigurationLeDemande() {
        // Arrange
        ProprietesPhotosReception objet = new ProprietesPhotosReception(ProprietesPhotosReception.Stockage.OBJET, null, SEAU);

        // Act
        StockageBinaires stockage = ConfigurationReceptionComplete.binaires(objet);

        // Assert
        assertThat(stockage).isInstanceOf(StockageBinairesObjetAdaptateur.class);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = " ")
    void doitSeRabattreSurLePointDAccesDAwsSansPointDeclare(String pointAcces) {
        // Arrange
        ProprietesPhotosReception.Objet aws = new ProprietesPhotosReception.Objet("photos", "ca-central-1", pointAcces);

        // Act
        String service = ConfigurationReceptionComplete.clientS3(aws).serviceName();

        // Assert
        assertThat(aws.pointAccesDeclare()).isEmpty();
        assertThat(SEAU.pointAccesDeclare()).isPresent();
        assertThat(service).isEqualTo("s3");
    }

    @Test
    void doitExigerLesReglagesDuStockageObjet() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesPhotosReception(ProprietesPhotosReception.Stockage.OBJET,
                null, null));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = " ")
    void doitExigerUnSeauPourLeStockageObjet(String seau) {
        // Arrange
        ProprietesPhotosReception.Objet sansSeau = new ProprietesPhotosReception.Objet(seau, "ca-central-1", null);

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new ProprietesPhotosReception(ProprietesPhotosReception.Stockage.OBJET,
                null, sansSeau));
    }

    @Test
    void doitPurgerLesPhotosDuTenantDetruit() {
        // Arrange
        StockagePhotosReceptionMemoire stockage = new StockagePhotosReceptionMemoire();
        LocataireId detruit = new LocataireId(UUID.randomUUID());
        BinairePhotoVue photo = new BinairePhotoVue(detruit.valeur(), UUID.randomUUID(), UUID.randomUUID(), "image/png");
        stockage.deposer(photo, new byte[] {1});
        PhotosReceptionLocataireEffaceEcouteur ecouteur = new PhotosReceptionLocataireEffaceEcouteur(
                new PurgerPhotosReceptionTenantGestionnaire(stockage));

        // Act
        ecouteur.purger(new LocataireEfface(detruit));

        // Assert
        assertThat(stockage.lire(photo)).isEmpty();
    }
}
