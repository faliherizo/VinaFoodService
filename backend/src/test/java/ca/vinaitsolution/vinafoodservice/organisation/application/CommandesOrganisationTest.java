package ca.vinaitsolution.vinafoodservice.organisation.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.CreerInstallationCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.CreerRegionCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.FermerInstallationCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.OuvrirLieuStockageCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.CreerInstallationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.CreerRegionGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.FermerInstallationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.OuvrirLieuStockageGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.TypesStructure;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.TypeStructureVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.CodeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.FuseauHoraire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.Implantation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.LieuStockageId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.RegionId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeInstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeLieuId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.InstallationRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.OrganisationFabrique;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.PartenaireMemoire;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Régions, sites et lieux de stockage sur doublures (VF-01a, CA-1 à CA-3). */
class CommandesOrganisationTest {

    private static final LocalDate AUJOURDHUI = LocalDate.parse("2026-11-10");
    private static final FuseauHoraire FUSEAU_PLATEFORME = new FuseauHoraire("America/Toronto");
    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur AUCUN_SITE = permission -> Optional.of(Set.of());
    private static final TypeStructureVue CAMP = new TypeStructureVue(UUID.randomUUID(), "CAMP", Map.of("fr-CA", "Camp"), true);
    private static final TypeStructureVue CHANTIER_RETIRE = new TypeStructureVue(UUID.randomUUID(), "CHANTIER",
            Map.of("fr-CA", "Chantier"), false);
    private static final TypeStructureVue FROID = new TypeStructureVue(UUID.randomUUID(), "REFRIGERE",
            Map.of("fr-CA", "Réfrigéré"), true);
    private static final TypeStructureVue CONGELE_RETIRE = new TypeStructureVue(UUID.randomUUID(), "CONGELE",
            Map.of("fr-CA", "Congelé"), false);
    private static final TypesStructure TYPES = (tenant, usage) -> usage == UsageCatalogue.TYPES_SITE
            ? List.of(CAMP, CHANTIER_RETIRE) : List.of(FROID, CONGELE_RETIRE);

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final InstallationRepositoryMemoire memoire = new InstallationRepositoryMemoire();
    private final CreerRegionGestionnaire creationRegion = new CreerRegionGestionnaire(memoire, UUID::randomUUID);
    private final CreerInstallationGestionnaire creation = new CreerInstallationGestionnaire(
            new CreerInstallationGestionnaire.Depots(memoire, memoire),
            new CreerInstallationGestionnaire.Services(UUID::randomUUID, horloge(), FUSEAU_PLATEFORME), TYPES);
    private final FermerInstallationGestionnaire fermeture = new FermerInstallationGestionnaire(memoire, new PartenaireMemoire(),
            horloge(), TOUT_LE_TENANT);
    private final OuvrirLieuStockageGestionnaire ouverture = lieux(TOUT_LE_TENANT);

    @Test
    void doitCreerUneRegionDuTenant() {
        // Act
        RegionId id = creationRegion.traiter(new CreerRegionCommande(locataire, "NORD", "Région Nord"));

        // Assert
        assertThat(memoire.existe(locataire, id)).isTrue();
    }

    @Test
    void doitRefuserUneRegionAuCodeDejaUtilise() {
        // Arrange
        creationRegion.traiter(new CreerRegionCommande(locataire, "NORD", "Région Nord"));
        CreerRegionCommande doublon = new CreerRegionCommande(locataire, "NORD", "Autre nord");

        // Act & Assert
        assertThatExceptionOfType(CodeDejaUtilise.class).isThrownBy(() -> creationRegion.traiter(doublon));
    }

    @Test
    void doitRapporterLeCodeEtLeNomDeRegionInvalidesEnUnePasse() {
        // Arrange
        CreerRegionCommande commande = new CreerRegionCommande(locataire, "nord", "N");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creationRegion.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.list(ErreurChamp.class))
                .extracting(ErreurChamp::champ).containsExactly("code", "nom");
    }

    @Test
    void doitOuvrirLeSiteAujourdhuiAuFuseauDeLaPlateformeSansAutrePrecision() {
        // Act
        InstallationId id = creation.traiter(site(Optional.empty(), CreerInstallationCommande.Implantation.aucune()));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(Installation::implantation)
                .isEqualTo(Implantation.ouverteLe(AUJOURDHUI, FUSEAU_PLATEFORME));
    }

    @Test
    void doitImplanterLeSiteDansSaRegionAvecSonFuseauEtSaCapacite() {
        // Arrange
        RegionId nord = creationRegion.traiter(new CreerRegionCommande(locataire, "NORD", "Région Nord"));
        CreerInstallationCommande commande = new CreerInstallationCommande(locataire, "CAMP-NORD", "Camp du lac Nord",
                Optional.of(LocalDate.parse("2027-04-01")), Optional.of(new TypeInstallationId(CAMP.id())),
                new CreerInstallationCommande.Implantation(Optional.of(nord.valeur()), Optional.of("America/Edmonton"),
                        OptionalInt.of(240)), OrganisationFabrique.AUTEUR);

        // Act
        InstallationId id = creation.traiter(commande);

        // Assert
        assertThat(memoire.charger(locataire, id)).get().satisfies(site -> {
            assertThat(site.periode().activeDu()).isEqualTo(LocalDate.parse("2027-04-01"));
            assertThat(site.implantation().region()).contains(nord);
            assertThat(site.implantation().fuseau()).isEqualTo(new FuseauHoraire("America/Edmonton"));
            assertThat(site.implantation().capacite()).contains(new Capacite(240));
            assertThat(site.type()).contains(new TypeInstallationId(CAMP.id()));
        });
    }

    @Test
    void doitRapporterToutesLesErreursDuSiteEnUnePasse() {
        // Arrange
        CreerInstallationCommande commande = new CreerInstallationCommande(locataire, "camp", "C", Optional.empty(),
                Optional.of(new TypeInstallationId(UUID.randomUUID())), new CreerInstallationCommande.Implantation(
                        Optional.of(UUID.randomUUID()), Optional.of("Lune/Base"), OptionalInt.of(0)), OrganisationFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("code", "organisation.code-invalide"),
                        new ErreurChamp("nom", "organisation.nom-invalide"),
                        new ErreurChamp("fuseau", "organisation.fuseau-invalide"),
                        new ErreurChamp("capacite", "organisation.capacite-invalide"),
                        new ErreurChamp("regionId", "organisation.installation.region-inconnue"),
                        new ErreurChamp("typeId", "organisation.installation.type-inconnu"));
    }

    @Test
    void doitRefuserLaRegionDUnAutreTenant() {
        // Arrange
        RegionId ailleurs = creationRegion.traiter(new CreerRegionCommande(new LocataireId(UUID.randomUUID()), "NORD", "Nord"));
        CreerInstallationCommande commande = site(Optional.empty(), new CreerInstallationCommande.Implantation(
                Optional.of(ailleurs.valeur()), Optional.empty(), OptionalInt.empty()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("regionId", "organisation.installation.region-inconnue"));
    }

    @ParameterizedTest
    @MethodSource("typesRefuses")
    void doitRefuserUnTypeDeSiteInconnuOuRetire(UUID type) {
        // Arrange
        CreerInstallationCommande commande = site(Optional.of(new TypeInstallationId(type)),
                CreerInstallationCommande.Implantation.aucune());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creation.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("typeId", "organisation.installation.type-inconnu"));
    }

    @Test
    void doitFermerUnSiteDuTenant() {
        // Arrange
        InstallationId id = site();

        // Act
        fermeture.traiter(new FermerInstallationCommande(locataire, id, LocalDate.parse("2027-03-31"),
                OrganisationFabrique.AUTEUR));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(site -> site.periode().estFermee()).isEqualTo(true);
    }

    @Test
    void doitRefuserDeFermerUnSiteDUnAutreTenant() {
        // Arrange
        FermerInstallationCommande commande = new FermerInstallationCommande(new LocataireId(UUID.randomUUID()), site(),
                LocalDate.parse("2027-03-31"), OrganisationFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(InstallationIntrouvable.class).isThrownBy(() -> fermeture.traiter(commande));
    }

    @Test
    void doitRefuserDeFermerUnSiteHorsDeLaPortee() {
        // Arrange
        FermerInstallationGestionnaire limitee = new FermerInstallationGestionnaire(memoire, new PartenaireMemoire(), horloge(),
                AUCUN_SITE);
        FermerInstallationCommande commande = new FermerInstallationCommande(locataire, site(), LocalDate.parse("2027-03-31"),
                OrganisationFabrique.AUTEUR);

        // Act & Assert
        assertThatExceptionOfType(InstallationIntrouvable.class).isThrownBy(() -> limitee.traiter(commande));
    }

    @Test
    void doitOuvrirUnLieuDeStockageTypeDansUnSiteDuTenant() {
        // Arrange
        InstallationId site = site();

        // Act
        LieuStockageId id = ouverture.traiter(new OuvrirLieuStockageCommande(locataire, site, "FROID", "Chambre froide",
                Optional.of(new TypeLieuId(FROID.id()))));

        // Assert
        assertThat(memoire.lieux()).singleElement().satisfies(lieu -> {
            assertThat(lieu.id()).isEqualTo(id);
            assertThat(lieu.installation()).isEqualTo(site);
            assertThat(lieu.type()).contains(new TypeLieuId(FROID.id()));
        });
    }

    @Test
    void doitRefuserUnTypeDeLieuHorsDuCatalogueDesigne() {
        // Arrange
        OuvrirLieuStockageCommande commande = new OuvrirLieuStockageCommande(locataire, site(), "FROID", "Chambre froide",
                Optional.of(new TypeLieuId(CAMP.id())));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ouverture.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("typeId", "organisation.lieu-stockage.type-inconnu"));
    }

    @Test
    void doitRefuserUnTypeDeLieuRetireDuCatalogue() {
        // Arrange
        OuvrirLieuStockageCommande commande = new OuvrirLieuStockageCommande(locataire, site(), "CONG", "Congélateur",
                Optional.of(new TypeLieuId(CONGELE_RETIRE.id())));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ouverture.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("typeId", "organisation.lieu-stockage.type-inconnu"));
    }

    @Test
    void doitValiderLeLieuAvantDeChercherLeSite() {
        // Arrange
        OuvrirLieuStockageCommande commande = new OuvrirLieuStockageCommande(locataire, new InstallationId(UUID.randomUUID()), "",
                "Chambre froide", Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ouverture.traiter(commande));
    }

    @Test
    void doitRefuserUnLieuDansUnSiteHorsDeLaPortee() {
        // Arrange
        OuvrirLieuStockageCommande commande = new OuvrirLieuStockageCommande(locataire, site(), "FROID", "Chambre froide",
                Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(InstallationIntrouvable.class).isThrownBy(() -> lieux(AUCUN_SITE).traiter(commande));
    }

    @Test
    void doitRefuserUnLieuDansUnSiteInconnu() {
        // Arrange
        OuvrirLieuStockageCommande commande = new OuvrirLieuStockageCommande(locataire, new InstallationId(UUID.randomUUID()),
                "FROID", "Chambre froide", Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(InstallationIntrouvable.class).isThrownBy(() -> ouverture.traiter(commande));
    }

    private OuvrirLieuStockageGestionnaire lieux(PorteeUtilisateur portee) {
        return new OuvrirLieuStockageGestionnaire(new OuvrirLieuStockageGestionnaire.Depots(memoire, memoire), UUID::randomUUID,
                portee, TYPES);
    }

    private CreerInstallationCommande site(Optional<TypeInstallationId> type, CreerInstallationCommande.Implantation implantation) {
        return new CreerInstallationCommande(locataire, "CAMP-NORD", "Camp du lac Nord", Optional.empty(), type, implantation,
                OrganisationFabrique.AUTEUR);
    }

    private InstallationId site() {
        return creation.traiter(new CreerInstallationCommande(locataire, "CAMP-NORD", "Camp du lac Nord",
                Optional.of(LocalDate.parse("2020-01-01")), Optional.empty(), CreerInstallationCommande.Implantation.aucune(),
                OrganisationFabrique.AUTEUR));
    }

    static Stream<UUID> typesRefuses() {
        return Stream.of(UUID.randomUUID(), CHANTIER_RETIRE.id(), FROID.id());
    }

    private static Horloge horloge() {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return Instant.parse("2026-11-10T15:00:00Z");
            }

            @Override
            public LocalDate aujourdhui() {
                return AUJOURDHUI;
            }
        };
    }
}
