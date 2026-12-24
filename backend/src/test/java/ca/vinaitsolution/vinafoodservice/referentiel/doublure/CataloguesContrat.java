package ca.vinaitsolution.vinafoodservice.referentiel.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Correspondance;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.ValeurCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CatalogueIntrouvable;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CodeCatalogueDejaUtilise;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CollisionCorrespondance;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.exception.CorrespondanceRemplacee;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CorrespondanceRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.ValeurCatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.CorrespondanceId;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Contrat des ports d'écriture des catalogues (MT-04), exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface CataloguesContrat {

    LocalDate RETRAIT = LocalDate.parse("2026-01-01");

    CatalogueRepository catalogues();

    ValeurCatalogueRepository valeurs();

    CorrespondanceRepository correspondances();

    @Test
    default void doitRelireUnCatalogueDansSonTenantSeulement() {
        // Arrange
        Catalogue catalogue = CatalogueFabrique.catalogue(new LocataireId(UUID.randomUUID()), "allergene");
        catalogues().ajouter(catalogue);

        // Act
        Optional<Catalogue> autreTenant = catalogues().charger(new LocataireId(UUID.randomUUID()), catalogue.id());

        // Assert
        assertThat(catalogues().charger(catalogue.locataire(), catalogue.id())).contains(catalogue);
        assertThat(autreTenant).isEmpty();
    }

    @Test
    default void doitRefuserUnCodeDeCatalogueDejaUtiliseDansLeTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        catalogues().ajouter(CatalogueFabrique.catalogue(locataire, "allergene"));
        Catalogue doublon = CatalogueFabrique.catalogue(locataire, "allergene");

        // Act & Assert
        assertThatExceptionOfType(CodeCatalogueDejaUtilise.class).isThrownBy(() -> catalogues().ajouter(doublon))
                .extracting(CodeCatalogueDejaUtilise::code).isEqualTo(CodeCatalogueDejaUtilise.CATALOGUE);
    }

    @Test
    default void doitRelireUneValeurModifieeEtRetiree() {
        // Arrange
        ValeurCatalogue valeur = CatalogueFabrique.valeur(catalogue("allergene"), "SESAME");
        valeurs().ajouter(valeur);
        valeur.modifier(CatalogueFabrique.presentation("SESAME — graines de sésame", 7));
        valeur.retirer(RETRAIT);
        valeurs().mettreAJour(valeur);

        // Act
        Optional<ValeurCatalogue> relue = valeurs().charger(valeur.locataire(), valeur.id());

        // Assert
        assertThat(relue).get().usingRecursiveComparison().isEqualTo(valeur);
    }

    @Test
    default void doitRelireUneValeurSuspenduePuisReactivee() {
        // Arrange
        ValeurCatalogue valeur = CatalogueFabrique.valeur(catalogue("allergene"), "SESAME");
        valeurs().ajouter(valeur);
        valeur.suspendre();
        valeurs().mettreAJour(valeur);
        ValeurCatalogue suspendue = valeurs().charger(valeur.locataire(), valeur.id()).orElseThrow();
        suspendue.reactiver();

        // Act
        valeurs().mettreAJour(suspendue);

        // Assert
        assertThat(valeurs().charger(valeur.locataire(), valeur.id())).get().usingRecursiveComparison().isEqualTo(suspendue);
    }

    @Test
    default void doitRelireUneValeurSuspendue() {
        // Arrange
        ValeurCatalogue valeur = CatalogueFabrique.valeur(catalogue("allergene"), "SESAME");
        valeurs().ajouter(valeur);
        valeur.suspendre();
        valeurs().mettreAJour(valeur);

        // Act
        Optional<ValeurCatalogue> relue = valeurs().charger(valeur.locataire(), valeur.id());

        // Assert
        assertThat(relue).get().extracting(ValeurCatalogue::estSuspendue).isEqualTo(true);
    }

    @Test
    default void doitModifierLesLibellesDUnCatalogueSansChangerSonCode() {
        // Arrange
        Catalogue catalogue = catalogue("type-preparation");
        Catalogue renomme = catalogue.renommer(CatalogueFabrique.libelles("Préparations des denrées"),
                CatalogueFabrique.modificationSur(catalogue));

        // Act
        catalogues().mettreAJour(renomme, catalogue.revision().version());

        // Assert
        assertThat(catalogues().charger(catalogue.locataire(), catalogue.id())).contains(renomme);
    }

    @Test
    default void doitRefuserLaSecondeModificationPrepareeSurLaMemeVersion() {
        // Arrange
        Catalogue catalogue = catalogue("type-preparation");
        Catalogue premiere = catalogue.renommer(CatalogueFabrique.libelles("Première"),
                CatalogueFabrique.modificationSur(catalogue));
        Catalogue seconde = catalogue.renommer(CatalogueFabrique.libelles("Seconde"),
                new Modification(catalogue.revision().version(), new Acteur("second-auteur"), CatalogueFabrique.MODIFIE_LE));
        catalogues().mettreAJour(premiere, catalogue.revision().version());

        // Act
        Throwable refus = catchThrowable(() -> catalogues().mettreAJour(seconde, catalogue.revision().version()));

        // Assert
        assertThat(refus).isInstanceOfSatisfying(ModificationConcurrente.class,
                conflit -> assertThat(conflit).usingRecursiveComparison().isEqualTo(premiere.revision().concurrente()));
        assertThat(catalogues().charger(catalogue.locataire(), catalogue.id())).contains(premiere);
    }

    @Test
    default void doitRelireLAuteurEtLInstantDeLaVersionCourante() {
        // Arrange
        Catalogue catalogue = catalogue("type-preparation");

        // Act
        Optional<Catalogue> relu = catalogues().charger(catalogue.locataire(), catalogue.id());

        // Assert
        assertThat(relu).get().extracting(Catalogue::revision).isEqualTo(
                new Revision(VersionAgregat.INITIALE, Optional.of(CatalogueFabrique.CREATRICE), CatalogueFabrique.CREE_LE));
    }

    @Test
    default void doitRefuserLaModificationDUnCatalogueInconnuDuTenantSansToucherLOriginal() {
        // Arrange
        Catalogue catalogue = catalogue("type-preparation");
        Catalogue autreTenant = new Catalogue(catalogue.id(), new LocataireId(UUID.randomUUID()), catalogue.code(),
                CatalogueFabrique.libelles("Détourné"), catalogue.revision());

        // Act
        Throwable refus = catchThrowable(() -> catalogues().mettreAJour(autreTenant, catalogue.revision().version()));

        // Assert
        assertThat(refus).isInstanceOf(CatalogueIntrouvable.class);
        assertThat(catalogues().charger(catalogue.locataire(), catalogue.id())).contains(catalogue);
        assertThat(catalogues().charger(autreTenant.locataire(), catalogue.id())).isEmpty();
    }

    @Test
    default void doitNeRelireAucuneValeurDepuisUnAutreTenant() {
        // Arrange
        ValeurCatalogue valeur = CatalogueFabrique.valeur(catalogue("allergene"), "SESAME");
        valeurs().ajouter(valeur);

        // Act
        Optional<ValeurCatalogue> relue = valeurs().charger(new LocataireId(UUID.randomUUID()), valeur.id());

        // Assert
        assertThat(relue).isEmpty();
    }

    @Test
    default void doitRefuserUnCodeDeValeurDejaUtiliseDansLeCatalogue() {
        // Arrange
        Catalogue catalogue = catalogue("allergene");
        valeurs().ajouter(CatalogueFabrique.valeur(catalogue, "SESAME"));
        ValeurCatalogue doublon = CatalogueFabrique.valeur(catalogue, "SESAME");

        // Act & Assert
        assertThatExceptionOfType(CodeCatalogueDejaUtilise.class).isThrownBy(() -> valeurs().ajouter(doublon))
                .extracting(CodeCatalogueDejaUtilise::code).isEqualTo(CodeCatalogueDejaUtilise.VALEUR);
    }

    @Test
    default void doitAccepterLeMemeCodeDeValeurDansUnAutreCatalogue() {
        // Arrange
        Catalogue allergenes = catalogue("allergene");
        valeurs().ajouter(CatalogueFabrique.valeur(allergenes, "AUTRE"));
        Catalogue preparations = CatalogueFabrique.catalogue(allergenes.locataire(), "type-preparation");
        catalogues().ajouter(preparations);
        ValeurCatalogue memeCode = CatalogueFabrique.valeur(preparations, "AUTRE");

        // Act
        valeurs().ajouter(memeCode);

        // Assert
        assertThat(valeurs().charger(memeCode.locataire(), memeCode.id())).isPresent();
    }

    @Test
    default void doitRelireUneCorrespondanceDansSonTenantSeulement() {
        // Arrange
        Correspondance correspondance = correspondance(valeur("SESAME"), "SES-1");

        // Act
        Optional<Correspondance> autreTenant = correspondances().charger(new LocataireId(UUID.randomUUID()),
                correspondance.id());

        // Assert
        assertThat(correspondances().charger(correspondance.locataire(), correspondance.id())).get()
                .usingRecursiveComparison().isEqualTo(correspondance);
        assertThat(autreTenant).isEmpty();
    }

    @Test
    default void doitRefuserUneSecondeCorrespondanceEnVigueurPourLaMemeOrigine() {
        // Arrange
        ValeurCatalogue sesame = valeur("SESAME");
        correspondance(sesame, "SES-1");
        Correspondance seconde = CatalogueFabrique.correspondance(sesame, CatalogueFabrique.origine("FOURN-A", "SES-1"));

        // Act & Assert
        assertThatExceptionOfType(CollisionCorrespondance.class).isThrownBy(() -> correspondances().ajouter(seconde));
    }

    @Test
    default void doitFermerLAncienneEtOuvrirLaRemplacante() {
        // Arrange
        ValeurCatalogue sesame = valeur("SESAME");
        Correspondance ancienne = correspondance(sesame, "SES-1");
        Correspondance remplacante = ancienne.remplacerPar(sesame, new CorrespondanceId(UUID.randomUUID()), RETRAIT);

        // Act
        correspondances().remplacer(ancienne, remplacante);

        // Assert
        assertThat(correspondances().charger(ancienne.locataire(), ancienne.id())).get()
                .extracting(relue -> relue.periode().effetAu()).isEqualTo(Optional.of(RETRAIT));
        assertThat(correspondances().charger(remplacante.locataire(), remplacante.id())).get()
                .extracting(relue -> relue.periode().estClose()).isEqualTo(false);
    }

    @Test
    default void doitRefuserDeRemplacerUneCorrespondanceDejaRemplacee() {
        // Arrange
        ValeurCatalogue sesame = valeur("SESAME");
        Correspondance ancienne = correspondance(sesame, "SES-1");
        Correspondance copiePerimee = correspondances().charger(ancienne.locataire(), ancienne.id()).orElseThrow();
        correspondances().remplacer(ancienne,
                ancienne.remplacerPar(sesame, new CorrespondanceId(UUID.randomUUID()), RETRAIT));
        Correspondance concurrente = copiePerimee.remplacerPar(sesame, new CorrespondanceId(UUID.randomUUID()), RETRAIT);

        // Act & Assert
        assertThatExceptionOfType(CorrespondanceRemplacee.class)
                .isThrownBy(() -> correspondances().remplacer(copiePerimee, concurrente));
    }

    private Catalogue catalogue(String code) {
        Catalogue catalogue = CatalogueFabrique.catalogue(new LocataireId(UUID.randomUUID()), code);
        catalogues().ajouter(catalogue);
        return catalogue;
    }

    private ValeurCatalogue valeur(String code) {
        ValeurCatalogue valeur = CatalogueFabrique.valeur(catalogue("allergene"), code);
        valeurs().ajouter(valeur);
        return valeur;
    }

    private Correspondance correspondance(ValeurCatalogue cible, String codeSource) {
        Correspondance correspondance = CatalogueFabrique.correspondance(cible,
                CatalogueFabrique.origine("FOURN-A", codeSource));
        correspondances().ajouter(correspondance);
        return correspondance;
    }
}
