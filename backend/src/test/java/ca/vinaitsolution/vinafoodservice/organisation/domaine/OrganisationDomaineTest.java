package ca.vinaitsolution.vinafoodservice.organisation.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.LieuStockage;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.ParametresOrganisation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Region;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.FermetureInvalide;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationFermee;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CatalogueTypesId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CleInstallation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CodeStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Description;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.FuseauHoraire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Implantation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.LieuStockageId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.NomStructure;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.PeriodeActivite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.RegionId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.ReglageSite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeInstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeLieuId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.OrganisationFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

class OrganisationDomaineTest {

    private final Installation installation = OrganisationFabrique.installation(new LocataireId(UUID.randomUUID()),
            "CAMP");

    @Test
    void doitModifierLeReglageEnGardantCodeTypeEtPeriode() {
        // Arrange
        RegionId sud = new RegionId(UUID.randomUUID());
        ReglageSite reglage = new ReglageSite(new NomStructure("Camp du lac"), new FuseauHoraire("America/Vancouver"),
                Optional.of(sud), Optional.of(new Capacite(80)));
        Instant le = OrganisationFabrique.CREATION.plusSeconds(60);

        // Act
        installation.modifier(reglage, OrganisationFabrique.surLaVersionCourante(installation, le));

        // Assert
        assertThat(installation.description()).isEqualTo(new Description(new CodeStructure("CAMP"), new NomStructure("Camp du lac")));
        assertThat(installation.implantation()).isEqualTo(new Implantation(PeriodeActivite.ouverteLe(OrganisationFabrique.OUVERTURE),
                new FuseauHoraire("America/Vancouver"), Optional.of(sud), Optional.of(new Capacite(80))));
        assertThat(installation.revision()).isEqualTo(new Revision(new VersionAgregat(1),
                Optional.of(OrganisationFabrique.AUTEUR), le));
    }

    @Test
    void doitRefuserUneModificationPrepareeSurUneVersionDepasseeSansRienChanger() {
        // Arrange
        installation.modifier(reglage("Camp du lac"), suivante(installation));
        Modification perimee = new Modification(VersionAgregat.INITIALE, new Acteur("autre"), OrganisationFabrique.CREATION);

        // Act
        Throwable refus = catchThrowable(() -> installation.modifier(reglage("Autre nom"), perimee));

        // Assert
        assertThat(refus).isInstanceOf(ModificationConcurrente.class);
        assertThat(installation.description().nom()).isEqualTo(new NomStructure("Camp du lac"));
        assertThat(installation.revision().version()).isEqualTo(new VersionAgregat(1));
    }

    @Test
    void doitRefuserDeModifierUnSiteFerme() {
        // Arrange
        installation.fermer(LocalDate.parse("2027-03-31"), suivante(installation));

        // Act & Assert
        assertThatExceptionOfType(InstallationFermee.class)
                .isThrownBy(() -> installation.modifier(reglage("Camp du lac"), suivante(installation)));
    }

    @Test
    void doitFaireAvancerLaRevisionALaFermeture() {
        // Act
        installation.fermer(LocalDate.parse("2027-03-31"), suivante(installation));

        // Assert
        assertThat(installation.revision().version()).isEqualTo(new VersionAgregat(1));
    }

    @Test
    void doitNaitreSansCatalogueDesigne() {
        // Act
        ParametresOrganisation parametres = ParametresOrganisation.initiaux(installation.locataire());

        // Assert
        assertThat(parametres.catalogue(UsageCatalogue.TYPES_SITE)).isEmpty();
        assertThat(parametres.catalogue(UsageCatalogue.TYPES_LIEU)).isEmpty();
        assertThat(parametres.locataire()).isEqualTo(installation.locataire());
    }

    @Test
    void doitDesignerUnUsageSansToucherALAutre() {
        // Arrange
        ParametresOrganisation parametres = ParametresOrganisation.initiaux(installation.locataire());
        CatalogueTypesId lieux = new CatalogueTypesId(UUID.randomUUID());

        // Act
        parametres.designer(UsageCatalogue.TYPES_LIEU, Optional.of(lieux));

        // Assert
        assertThat(parametres.catalogue(UsageCatalogue.TYPES_LIEU)).contains(lieux);
        assertThat(parametres.catalogue(UsageCatalogue.TYPES_SITE)).isEmpty();
    }

    @Test
    void doitDesignerPuisRetirerLeCatalogueDUnUsage() {
        // Arrange
        ParametresOrganisation parametres = ParametresOrganisation.initiaux(installation.locataire());
        parametres.designer(UsageCatalogue.TYPES_SITE, Optional.of(new CatalogueTypesId(UUID.randomUUID())));

        // Act
        parametres.designer(UsageCatalogue.TYPES_SITE, Optional.empty());

        // Assert
        assertThat(parametres.catalogue(UsageCatalogue.TYPES_SITE)).isEmpty();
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
    @ValueSource(strings = {"NORD", "C1", "CAMP-NORD", "CUISINE_CENTRALE"})
    void doitAccepterUnCodeConforme(String code) {
        // Act
        CodeStructure valeur = new CodeStructure(code);

        // Assert
        assertThat(valeur.valeur()).isEqualTo(code);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"camp", "-CAMP", "CODE-DE-PLUS-DE-TRENTE-CARACTERES"})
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
        NomStructure nom = new NomStructure("  Camp du lac Nord  ");

        // Assert
        assertThat(nom.valeur()).isEqualTo("Camp du lac Nord");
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
        installation.fermer(LocalDate.parse("2027-03-31"), suivante(installation));

        // Assert
        assertThat(installation.periode().activeAu()).contains(LocalDate.parse("2027-03-31"));
    }

    @Test
    void doitRefuserUneSecondeFermeture() {
        // Arrange
        installation.fermer(LocalDate.parse("2027-03-31"), suivante(installation));

        // Act & Assert
        assertThatExceptionOfType(InstallationFermee.class).isThrownBy(() -> installation.fermer(LocalDate.parse(
                "2027-04-30"), suivante(installation)));
    }

    @Test
    void doitRefuserUneFermetureAvantLOuverture() {
        // Act & Assert
        assertThatExceptionOfType(FermetureInvalide.class).isThrownBy(() -> installation.fermer(LocalDate.parse(
                "2019-12-31"), suivante(installation)));
    }

    @Test
    void doitOuvrirUnLieuDeStockageTypeRattacheAuTenantEtAuSite() {
        // Arrange
        TypeLieuId froid = new TypeLieuId(UUID.randomUUID());

        // Act
        LieuStockage lieu = installation.ouvrirLieuStockage(new LieuStockageId(UUID.randomUUID()),
                OrganisationFabrique.description("FROID"), Optional.of(froid));

        // Assert
        assertThat(lieu.locataire()).isEqualTo(installation.locataire());
        assertThat(lieu.installation()).isEqualTo(installation.id());
        assertThat(lieu.type()).contains(froid);
    }

    @Test
    void doitRefuserUnLieuDeStockageDansUnSiteFerme() {
        // Arrange
        installation.fermer(LocalDate.parse("2027-03-31"), suivante(installation));

        // Act & Assert
        assertThatExceptionOfType(InstallationFermee.class).isThrownBy(() -> installation.ouvrirLieuStockage(
                new LieuStockageId(UUID.randomUUID()), OrganisationFabrique.description("FROID"), Optional.empty()));
    }

    @Test
    void doitGarderFuseauRegionEtCapaciteALaFermeture() {
        // Arrange
        RegionId nord = new RegionId(UUID.randomUUID());
        Installation camp = new Installation(new CleInstallation(installation.locataire(), new InstallationId(UUID.randomUUID())),
                OrganisationFabrique.description("CAMP"), new Implantation(PeriodeActivite.ouverteLe(OrganisationFabrique.OUVERTURE),
                new FuseauHoraire("America/Edmonton"), Optional.of(nord), Optional.of(new Capacite(240))),
                Revision.initiale(OrganisationFabrique.AUTEUR, OrganisationFabrique.CREATION));

        // Act
        camp.fermer(LocalDate.parse("2027-03-31"), suivante(camp));

        // Assert
        assertThat(camp.implantation()).isEqualTo(new Implantation(new PeriodeActivite(OrganisationFabrique.OUVERTURE,
                Optional.of(LocalDate.parse("2027-03-31"))), new FuseauHoraire("America/Edmonton"), Optional.of(nord),
                Optional.of(new Capacite(240))));
    }

    @Test
    void doitOuvrirUneImplantationSansRegionNiCapacite() {
        // Act
        Implantation implantation = Implantation.ouverteLe(OrganisationFabrique.OUVERTURE, OrganisationFabrique.FUSEAU);

        // Assert
        assertThat(implantation.periode()).isEqualTo(PeriodeActivite.ouverteLe(OrganisationFabrique.OUVERTURE));
        assertThat(implantation.region()).isEmpty();
        assertThat(implantation.capacite()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"America/Toronto, America/Toronto", "America/Montreal, America/Montreal", "Europe/Paris, Europe/Paris"})
    void doitAccepterUnFuseauIana(String texte, String attendu) {
        // Act
        FuseauHoraire fuseau = new FuseauHoraire(texte);

        // Assert
        assertThat(fuseau.valeur()).isEqualTo(attendu);
        assertThat(fuseau.zone()).isEqualTo(ZoneId.of(attendu));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"UTC", "+05:00", "Etc/GMT+5", "SystemV/EST5", "America/Atlantide", "Amerique/Montreal"})
    void doitRefuserUnFuseauInconnuOuSansRegleDHeureAvancee(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new FuseauHoraire(texte))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("fuseau", "organisation.fuseau-invalide"));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 100_000})
    void doitAccepterUneCapaciteAuxBornes(int couverts) {
        // Act
        Capacite capacite = new Capacite(couverts);

        // Assert
        assertThat(capacite.valeur()).isEqualTo(couverts);
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 0, 100_001})
    void doitRefuserUneCapaciteHorsBornes(int couverts) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Capacite(couverts))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("capacite", "organisation.capacite-invalide"));
    }

    @Test
    void doitRattacherLaRegionAuTenant() {
        // Act
        Region region = OrganisationFabrique.region(installation.locataire(), "NORD");

        // Assert
        assertThat(region.locataire()).isEqualTo(installation.locataire());
        assertThat(region.description().code()).isEqualTo(new CodeStructure("NORD"));
    }

    private static ReglageSite reglage(String nom) {
        return new ReglageSite(new NomStructure(nom), OrganisationFabrique.FUSEAU, Optional.empty(), Optional.empty());
    }

    /** Modification préparée sur la version courante du site. */
    private static Modification suivante(Installation site) {
        return OrganisationFabrique.surLaVersionCourante(site, OrganisationFabrique.CREATION);
    }
}
