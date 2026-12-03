package ca.vinaitsolution.vinafoodservice.organisation.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.ParametresOrganisation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Unite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.FermetureInvalide;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationFermee;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CatalogueTypesId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CodeStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NomStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeActivite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeInstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.OrganisationFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

class OrganisationDomaineTest {

    private final Installation installation = OrganisationFabrique.installation(new LocataireId(UUID.randomUUID()),
            "HGAT");

    @Test
    void doitNaitreSansCatalogueDesTypesDesigne() {
        // Act
        ParametresOrganisation parametres = ParametresOrganisation.initiaux(installation.locataire());

        // Assert
        assertThat(parametres.catalogueTypes()).isEmpty();
        assertThat(parametres.locataire()).isEqualTo(installation.locataire());
    }

    @Test
    void doitDesignerPuisRetirerLeCatalogueDesTypes() {
        // Arrange
        ParametresOrganisation parametres = ParametresOrganisation.initiaux(installation.locataire());
        parametres.designerCatalogueTypes(Optional.of(new CatalogueTypesId(UUID.randomUUID())));

        // Act
        parametres.designerCatalogueTypes(Optional.empty());

        // Assert
        assertThat(parametres.catalogueTypes()).isEmpty();
    }

    @Test
    void doitNaitreSansType() {
        // Act
        Optional<TypeInstallationId> type = installation.type();

        // Assert
        assertThat(type).isEmpty();
    }

    @Test
    void doitClasserLInstallationDansUnType() {
        // Arrange
        TypeInstallationId type = new TypeInstallationId(UUID.randomUUID());

        // Act
        installation.classer(type);

        // Assert
        assertThat(installation.type()).contains(type);
    }

    @ParameterizedTest
    @ValueSource(strings = {"HGAT", "4E", "MED-4E", "CH_PONTIAC"})
    void doitAccepterUnCodeConforme(String code) {
        // Act
        CodeStructure valeur = new CodeStructure(code);

        // Assert
        assertThat(valeur.valeur()).isEqualTo(code);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"hgat", "-HGAT", "CODE-DE-PLUS-DE-TRENTE-CARACTERES"})
    void doitRefuserUnCodeNonConforme(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeStructure(code));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"H"})
    void doitRefuserUnNomTropCourt(String nom) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomStructure(nom));
    }

    @Test
    void doitRefuserUnNomTropLong() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomStructure("n".repeat(151)));
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 150})
    void doitAccepterUnNomAuxBornesDeLongueur(int longueur) {
        // Act
        NomStructure nom = new NomStructure("n".repeat(longueur));

        // Assert
        assertThat(nom.valeur()).hasSize(longueur);
    }

    @Test
    void doitConserverLeNomSansEspacesDeBord() {
        // Act
        NomStructure nom = new NomStructure("  Hôpital de Hull  ");

        // Assert
        assertThat(nom.valeur()).isEqualTo("Hôpital de Hull");
    }

    @ParameterizedTest
    @CsvSource({"2019-12-31, false", "2020-01-01, true", "2027-03-30, true", "2027-03-31, false"})
    void doitEvaluerLActiviteDuPremierJourInclusAuDernierExclu(LocalDate jour, boolean attendu) {
        // Arrange
        PeriodeActivite periode = new PeriodeActivite(OrganisationFabrique.OUVERTURE, Optional.of(
                LocalDate.parse("2027-03-31")));

        // Act
        boolean active = periode.estActiveLe(jour);

        // Assert
        assertThat(active).isEqualTo(attendu);
    }

    @Test
    void doitResterActiveSansFermeture() {
        // Act
        boolean active = PeriodeActivite.ouverteLe(OrganisationFabrique.OUVERTURE).estActiveLe(LocalDate.parse("2099-01-01"));

        // Assert
        assertThat(active).isTrue();
    }

    @Test
    void doitFermerUneInstallationOuverte() {
        // Act
        installation.fermer(LocalDate.parse("2027-03-31"));

        // Assert
        assertThat(installation.periode().activeAu()).contains(LocalDate.parse("2027-03-31"));
    }

    @Test
    void doitRefuserUneSecondeFermeture() {
        // Arrange
        installation.fermer(LocalDate.parse("2027-03-31"));

        // Act & Assert
        assertThatExceptionOfType(InstallationFermee.class).isThrownBy(() -> installation.fermer(LocalDate.parse(
                "2027-04-30")));
    }

    @Test
    void doitRefuserUneFermetureAvantLOuverture() {
        // Act & Assert
        assertThatExceptionOfType(FermetureInvalide.class).isThrownBy(() -> installation.fermer(LocalDate.parse(
                "2019-12-31")));
    }

    @Test
    void doitOuvrirUneUniteRattacheeAuTenantEtALInstallation() {
        // Act
        Unite unite = installation.ouvrirUnite(new UniteId(UUID.randomUUID()), OrganisationFabrique.description("4E"));

        // Assert
        assertThat(unite.locataire()).isEqualTo(installation.locataire());
        assertThat(unite.installation()).isEqualTo(installation.id());
    }

    @Test
    void doitRefuserUneUniteDansUneInstallationFermee() {
        // Arrange
        installation.fermer(LocalDate.parse("2027-03-31"));

        // Act & Assert
        assertThatExceptionOfType(InstallationFermee.class).isThrownBy(() -> installation.ouvrirUnite(
                new UniteId(UUID.randomUUID()), OrganisationFabrique.description("4E")));
    }
}
