package ca.vinaitsolution.vinafoodservice.organisation.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.CreerInstallationCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.CreerUniteCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.FermerInstallationCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.CreerInstallationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.CreerUniteGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.FermerInstallationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.Installation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.exception.InstallationIntrouvable;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.TypeInstallationVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeInstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.InstallationRepositoryMemoire;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CommandesOrganisationTest {

    private static final LocalDate AUJOURDHUI = LocalDate.parse("2026-11-10");
    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur AUCUNE_INSTALLATION = permission -> Optional.of(Set.of());
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final InstallationRepositoryMemoire memoire = new InstallationRepositoryMemoire();
    private static final TypeInstallationVue HOPITAL = new TypeInstallationVue(UUID.randomUUID(), "CH",
            Map.of("fr-CA", "Centre hospitalier"), true);
    private static final TypeInstallationVue RETIRE = new TypeInstallationVue(UUID.randomUUID(), "CLSC",
            Map.of("fr-CA", "CLSC"), false);
    private final CreerInstallationGestionnaire creation = new CreerInstallationGestionnaire(memoire, UUID::randomUUID,
            horloge(), tenant -> List.of(HOPITAL, RETIRE));
    private final FermerInstallationGestionnaire fermeture = new FermerInstallationGestionnaire(memoire, TOUT_LE_TENANT);
    private final CreerUniteGestionnaire creationUnite = new CreerUniteGestionnaire(memoire, memoire,
            UUID::randomUUID, TOUT_LE_TENANT);

    @Test
    void doitOuvrirLInstallationAujourdhuiSansDateFournie() {
        // Act
        InstallationId id = creation.traiter(new CreerInstallationCommande(locataire, "HGAT", "Hôpital de Gatineau",
                Optional.empty(), Optional.empty()));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(Installation::periode)
                .extracting(periode -> periode.activeDu()).isEqualTo(AUJOURDHUI);
    }

    @Test
    void doitOuvrirLInstallationALaDateFournie() {
        // Act
        InstallationId id = creation.traiter(new CreerInstallationCommande(locataire, "HGAT", "Hôpital de Gatineau",
                Optional.of(LocalDate.parse("2027-04-01")), Optional.empty()));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(installation -> installation.periode().activeDu())
                .isEqualTo(LocalDate.parse("2027-04-01"));
    }

    @Test
    void doitRapporterLeCodeEtLeNomInvalidesEnUnePasse() {
        // Arrange
        CreerInstallationCommande commande = new CreerInstallationCommande(locataire, "hgat", "H", Optional.empty(),
                Optional.empty());

        // Act & Assert
        assertThatThrownBy(() -> creation.traiter(commande)).isInstanceOf(ValidationEchouee.class)
                .extracting(e -> ((ValidationEchouee) e).erreurs()).asList().extracting(e -> ((ErreurChamp) e).champ())
                .containsExactly("code", "nom");
    }

    @Test
    void doitClasserLInstallationDansUnTypeEnVigueur() {
        // Act
        InstallationId id = creation.traiter(new CreerInstallationCommande(locataire, "HGAT", "Hôpital de Gatineau",
                Optional.empty(), Optional.of(new TypeInstallationId(HOPITAL.id()))));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(Installation::type)
                .isEqualTo(Optional.of(new TypeInstallationId(HOPITAL.id())));
    }

    @ParameterizedTest
    @MethodSource("typesRefuses")
    void doitRefuserUnTypeInconnuOuRetire(UUID type) {
        // Arrange
        CreerInstallationCommande commande = new CreerInstallationCommande(locataire, "HGAT", "Hôpital de Gatineau",
                Optional.empty(), Optional.of(new TypeInstallationId(type)));

        // Act & Assert
        assertThatThrownBy(() -> creation.traiter(commande)).isInstanceOf(ValidationEchouee.class)
                .extracting(e -> ((ValidationEchouee) e).erreurs()).asList()
                .containsExactly(new ErreurChamp("typeId", "organisation.installation.type-inconnu"));
    }

    @Test
    void doitFermerUneInstallationDuTenant() {
        // Arrange
        InstallationId id = installation();

        // Act
        fermeture.traiter(new FermerInstallationCommande(locataire, id, LocalDate.parse("2027-03-31")));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(installation -> installation.periode().estFermee())
                .isEqualTo(true);
    }

    @Test
    void doitRefuserDeFermerUneInstallationDUnAutreTenant() {
        // Arrange
        FermerInstallationCommande commande = new FermerInstallationCommande(new LocataireId(UUID.randomUUID()),
                installation(), LocalDate.parse("2027-03-31"));

        // Act & Assert
        assertThatExceptionOfType(InstallationIntrouvable.class).isThrownBy(() -> fermeture.traiter(commande));
    }

    @Test
    void doitAjouterUneUniteAUneInstallationDuTenant() {
        // Arrange
        InstallationId installation = installation();

        // Act
        UniteId id = creationUnite.traiter(new CreerUniteCommande(locataire, installation, "4E", "Médecine 4e est"));

        // Assert
        assertThat(memoire.unites()).singleElement().satisfies(unite -> {
            assertThat(unite.id()).isEqualTo(id);
            assertThat(unite.installation()).isEqualTo(installation);
        });
    }

    @Test
    void doitValiderLUniteAvantDeChercherLInstallation() {
        // Arrange
        CreerUniteCommande commande = new CreerUniteCommande(locataire, new InstallationId(UUID.randomUUID()), "",
                "Médecine");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creationUnite.traiter(commande));
    }

    @Test
    void doitRefuserUneUniteDansUneInstallationHorsDeLaPortee() {
        // Arrange
        CreerUniteGestionnaire limitee = new CreerUniteGestionnaire(memoire, memoire, UUID::randomUUID, AUCUNE_INSTALLATION);
        CreerUniteCommande commande = new CreerUniteCommande(locataire, installation(), "4E", "Médecine 4e est");

        // Act & Assert
        assertThatExceptionOfType(InstallationIntrouvable.class).isThrownBy(() -> limitee.traiter(commande));
    }

    @Test
    void doitRefuserDeFermerUneInstallationHorsDeLaPortee() {
        // Arrange
        FermerInstallationGestionnaire limitee = new FermerInstallationGestionnaire(memoire, AUCUNE_INSTALLATION);
        FermerInstallationCommande commande = new FermerInstallationCommande(locataire, installation(),
                LocalDate.parse("2027-03-31"));

        // Act & Assert
        assertThatExceptionOfType(InstallationIntrouvable.class).isThrownBy(() -> limitee.traiter(commande));
    }

    @Test
    void doitRefuserUneUniteDansUneInstallationInconnue() {
        // Arrange
        CreerUniteCommande commande = new CreerUniteCommande(locataire, new InstallationId(UUID.randomUUID()), "4E",
                "Médecine 4e est");

        // Act & Assert
        assertThatExceptionOfType(InstallationIntrouvable.class).isThrownBy(() -> creationUnite.traiter(commande));
    }

    private InstallationId installation() {
        return creation.traiter(new CreerInstallationCommande(locataire, "HGAT", "Hôpital de Gatineau",
                Optional.of(LocalDate.parse("2020-01-01")), Optional.empty()));
    }

    static Stream<UUID> typesRefuses() {
        return Stream.of(UUID.randomUUID(), RETIRE.id());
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
