package ca.vinaitsolution.vinafoodservice.identite.application;

import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ChangementAppartenance;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AccesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ResoudrePermissionsRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ResoudrePermissionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.AttributionVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.RoleVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.AppartenanceOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AppartenanceId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CibleAppartenance;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PeriodeAppartenance;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AppartenanceOrganisationMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.OrganisationsPartenairesFixes;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * MT-07, règle 4 et CA-5 : rôles attribués, plus l'administration des accès pour l'administrateur initial, sans plus ;
 * VF-01c : un utilisateur d'une organisation partenaire n'a de portée que sur les sites qu'elle dessert aujourd'hui ;
 * VF-85 (ADR 0201) : le donneur d'ordre exige une appartenance positive en vigueur au jour ; sans elle, aucune permission.
 */
class ResoudrePermissionsTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final UUID HULL = UUID.randomUUID();
    private static final UUID CAMP = UUID.randomUUID();
    private static final PermissionsEffectivesVue ATTRIBUEES = new PermissionsEffectivesVue(Set.of("recette.lire"),
            Map.of("organisation.lire", Set.of(HULL)));

    /** Jour de l'horloge des essais. */
    private static final LocalDate AUJOURDHUI = LocalDate.of(2026, 7, 1);
    private static final LocalDate DEBUT = LocalDate.of(2026, 1, 5);

    private final AppartenanceOrganisationMemoire appartenances = new AppartenanceOrganisationMemoire();
    private final OrganisationsPartenairesFixes organisations = new OrganisationsPartenairesFixes();
    private final HorlogeReglable horloge = new HorlogeReglable(AUJOURDHUI.atStartOfDay(ZoneOffset.UTC).toInstant());

    @Test
    void doitRendreLesPermissionsAttribueesAuDonneurDOrdreRattache() {
        // Arrange
        rattacherAuDonneurDOrdre("j");
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), false);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).contains(ATTRIBUEES.duDonneurDOrdre());
    }

    @Test
    void doitNeDonnerAucunePartDuBudgetALAdministrateurInitialSansAttribution() {
        // Arrange
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.empty()), true);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::partBudget).isEqualTo(new PartBudget.Aucune());
    }

    @Test
    void doitDonnerALAdministrateurInitialLAdministrationDesAccesSeulement() {
        // Arrange
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.empty()), true);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::toutesPortees)
                .isEqualTo(Set.of("identite.lire", "identite.administrer"));
    }

    @Test
    void doitCumulerLesRolesDeLAdministrateurInitialRattacheAuDonneurDOrdre() {
        // Arrange
        rattacherAuDonneurDOrdre("j");
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), true);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().satisfies(effectives -> {
            assertThat(effectives.toutLeTenant()).containsExactlyInAnyOrder("recette.lire", "identite.lire",
                    "identite.administrer");
            assertThat(effectives.installationsAutorisees("organisation.lire")).contains(Set.of(HULL));
            assertThat(effectives.installationsAutorisees("recette.lire")).isEmpty();
        });
    }

    @Test
    void doitRestreindreUnPrestataireAuxSitesQuIlDessert() {
        // Arrange
        UUID prestataire = rattacher("j");
        organisations.inscrire(LOCATAIRE, prestataire, Set.of(CAMP, HULL));
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), false);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().satisfies(effectives -> {
            assertThat(effectives.toutLeTenant()).isEmpty();
            assertThat(effectives.installationsAutorisees("recette.lire")).contains(Set.of(CAMP, HULL));
            assertThat(effectives.installationsAutorisees("organisation.lire")).contains(Set.of(HULL));
        });
    }

    @Test
    void doitRetirerTouteInstallationAUnFournisseurOuAUneOrganisationDisparue() {
        // Arrange
        rattacher("j");
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), false);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().satisfies(effectives -> {
            assertThat(effectives.toutesPortees()).containsExactlyInAnyOrder("recette.lire", "organisation.lire");
            assertThat(effectives.installationsAutorisees("recette.lire")).contains(Set.of());
            assertThat(effectives.installationsAutorisees("organisation.lire")).contains(Set.of());
        });
    }

    @Test
    void doitRattacherLUtilisateurDUnFournisseurASonFournisseurSansAucunSite() {
        // Arrange
        UUID fournisseur = rattacher("j");
        organisations.inscrireFournisseur(LOCATAIRE, fournisseur);
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), false);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().satisfies(effectives -> {
            assertThat(effectives.fournisseur()).contains(fournisseur);
            assertThat(effectives.installationsAutorisees("recette.lire")).contains(Set.of());
        });
    }

    @Test
    void doitNeRattacherAucunFournisseurAUnEmployeDUnPrestataire() {
        // Arrange
        UUID prestataire = rattacher("j");
        organisations.inscrire(LOCATAIRE, prestataire, Set.of(CAMP));
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), false);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::fournisseur).isEqualTo(Optional.empty());
    }

    @Test
    void doitNeRattacherAucunFournisseurAUnUtilisateurDuDonneurDOrdre() {
        // Arrange
        rattacherAuDonneurDOrdre("k");
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), false);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "k", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::fournisseur).isEqualTo(Optional.empty());
    }

    @Test
    void doitRetirerLAdministrationDesAccesAUnUtilisateurRattache() {
        // Arrange
        UUID prestataire = rattacher("j");
        organisations.inscrire(LOCATAIRE, prestataire, Set.of(CAMP));
        PermissionsEffectivesVue administrateur = new PermissionsEffectivesVue(Set.of("identite.lire", "identite.administrer",
                "organisation.lire"), Map.of());
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(administrateur)), false);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::toutesPortees).isEqualTo(Set.of("organisation.lire"));
    }

    @Test
    void doitLaisserLAdministrationDesAccesAuTenantPourLAdministrateurInitialRattache() {
        // Arrange
        UUID prestataire = rattacher("j");
        organisations.inscrire(LOCATAIRE, prestataire, Set.of(CAMP));
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), true);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().satisfies(effectives -> {
            assertThat(effectives.toutLeTenant()).containsExactlyInAnyOrder("identite.lire", "identite.administrer");
            assertThat(effectives.installationsAutorisees("recette.lire")).contains(Set.of(CAMP));
        });
    }

    private UUID rattacher(String sujet) {
        UUID organisation = UUID.randomUUID();
        ouvrir(sujet, new CibleAppartenance.Partenaire(new OrganisationPartenaireId(organisation)), PeriodeAppartenance.depuis(DEBUT));
        return organisation;
    }

    private void rattacherAuDonneurDOrdre(String sujet) {
        ouvrir(sujet, new CibleAppartenance.DonneurDOrdre(), PeriodeAppartenance.depuis(DEBUT));
    }

    private void ouvrir(String sujet, CibleAppartenance cible, PeriodeAppartenance periode) {
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(LOCATAIRE, sujet);
        appartenances.connaitre(utilisateur);
        appartenances.appliquer(LOCATAIRE, new ChangementAppartenance.Ouverture(new AppartenanceOrganisation(
                new AppartenanceId(UUID.randomUUID()), LOCATAIRE, utilisateur.id(), cible, periode)));
    }

    private ResoudrePermissionsGestionnaire resolution(AccesLecture lecture, boolean estAdministrateurInitial) {
        return new ResoudrePermissionsGestionnaire(lecture, registre(estAdministrateurInitial), appartenances, organisations);
    }

    private static RegistreLocataires registre(boolean estAdministrateurInitial) {
        return new RegistreLocataires() {
            @Override
            public boolean estActif(LocataireId locataire) {
                return true;
            }

            @Override
            public boolean estAdministrateurInitial(LocataireId locataire, String sujet) {
                return estAdministrateurInitial;
            }
        };
    }

    private static AccesLecture lecture(Optional<PermissionsEffectivesVue> attribuees) {
        return new AccesLecture() {
            @Override
            public List<RoleVue> roles(LocataireId locataire) {
                return List.of();
            }

            @Override
            public Page<UtilisateurVue> utilisateurs(LocataireId locataire, Pagination pagination) {
                return new Page<>(List.of(), 1, 1, 0);
            }

            @Override
            public Optional<UtilisateurVue> utilisateur(LocataireId locataire, UtilisateurId id) {
                return Optional.empty();
            }

            @Override
            public List<AttributionVue> attributions(LocataireId locataire, UtilisateurId utilisateur) {
                return List.of();
            }

            @Override
            public Optional<PermissionsEffectivesVue> permissionsDe(LocataireId locataire, String sujet) {
                return attribuees;
            }
        };
    }

    @Test
    void doitRattacherLEmployeDUnPrestataireASonPrestataire() {
        // Arrange
        UUID prestataire = rattacher("j");
        organisations.inscrire(LOCATAIRE, prestataire, Set.of(CAMP));
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), false);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::rattachement)
                .isEqualTo(new PermissionsEffectivesVue.Rattachement.Prestataire(prestataire));
    }

    @Test
    void doitRattacherAuSeulFournisseurUnUtilisateurDUnFournisseur() {
        // Arrange
        UUID fournisseur = rattacher("j");
        organisations.inscrireFournisseur(LOCATAIRE, fournisseur);
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), false);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::rattachement)
                .isEqualTo(new PermissionsEffectivesVue.Rattachement.Fournisseur(fournisseur));
    }

    @Test
    void doitRattacherAuDonneurDOrdreLUtilisateurQuiLuiAppartient() {
        // Arrange
        rattacherAuDonneurDOrdre("k");
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), false);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "k", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::rattachement)
                .isEqualTo(new PermissionsEffectivesVue.Rattachement.DonneurDOrdre());
    }

    @Test
    void doitRattacherAUnPrestataireSansSiteLUtilisateurDUneOrganisationDisparue() {
        // Arrange
        UUID disparue = rattacher("j");
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), false);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().satisfies(effectives -> {
            assertThat(effectives.rattachement()).isEqualTo(new PermissionsEffectivesVue.Rattachement.Prestataire(disparue));
            assertThat(effectives.installationsAutorisees("recette.lire")).contains(Set.of());
        });
    }

    @Test
    void doitGarderSonPrestataireALAdministrateurInitialRattache() {
        // Arrange
        UUID prestataire = rattacher("j");
        organisations.inscrire(LOCATAIRE, prestataire, Set.of(CAMP));
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), true);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::rattachement)
                .isEqualTo(new PermissionsEffectivesVue.Rattachement.Prestataire(prestataire));
    }

    @Test
    void doitDonnerLeSiteEntierAuSeulDonneurDOrdreRattache() {
        // Arrange
        rattacherAuDonneurDOrdre("j");
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), false);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::partBudget).isEqualTo(new PartBudget.SiteEntier());
    }

    @Test
    void doitRetirerToutePermissionAUnUtilisateurSansAppartenance() {
        // Arrange
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), false);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "sans", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).contains(PermissionsEffectivesVue.sansAppartenance());
    }

    @Test
    void doitNeDonnerAucunePartAUnUtilisateurSansAppartenance() {
        // Arrange
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), false);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "sans", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::partBudget).isEqualTo(new PartBudget.Aucune());
    }

    @Test
    void doitTraiterCommeSansAppartenanceUnDonneurDOrdreDontLaPeriodeEstTerminee() {
        // Arrange
        ouvrir("ancien", new CibleAppartenance.DonneurDOrdre(), new PeriodeAppartenance(DEBUT, Optional.of(AUJOURDHUI)));
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), false);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "ancien", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).contains(PermissionsEffectivesVue.sansAppartenance());
    }

    @Test
    void doitTraiterCommeSansAppartenanceUnePeriodeQuiCommenceDemain() {
        // Arrange
        ouvrir("futur", new CibleAppartenance.DonneurDOrdre(), PeriodeAppartenance.depuis(AUJOURDHUI.plusDays(1)));
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), false);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "futur", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::rattachement)
                .isEqualTo(new PermissionsEffectivesVue.Rattachement.SansAppartenance());
    }

    @Test
    void doitNeLaisserQueLAdministrationDesAccesALAdministrateurInitialSansAppartenance() {
        // Arrange
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), true);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "sans", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).contains(new PermissionsEffectivesVue(Set.of("identite.lire", "identite.administrer"), Map.of(),
                new PermissionsEffectivesVue.Rattachement.SansAppartenance()));
    }

    @Test
    void doitSuivreLePrestataireDontLaPeriodeCouvreAujourdhui() {
        // Arrange
        UUID ancien = UUID.randomUUID();
        UUID actuel = UUID.randomUUID();
        organisations.inscrire(LOCATAIRE, actuel, Set.of(CAMP));
        Utilisateur cheffe = IdentiteFabrique.utilisateur(LOCATAIRE, "cheffe");
        appartenances.connaitre(cheffe);
        appartenances.appliquer(LOCATAIRE, new ChangementAppartenance.Ouverture(new AppartenanceOrganisation(
                new AppartenanceId(UUID.randomUUID()), LOCATAIRE, cheffe.id(),
                new CibleAppartenance.Partenaire(new OrganisationPartenaireId(ancien)), new PeriodeAppartenance(DEBUT, Optional.of(AUJOURDHUI)))));
        appartenances.appliquer(LOCATAIRE, new ChangementAppartenance.Ouverture(new AppartenanceOrganisation(
                new AppartenanceId(UUID.randomUUID()), LOCATAIRE, cheffe.id(),
                new CibleAppartenance.Partenaire(new OrganisationPartenaireId(actuel)), PeriodeAppartenance.depuis(AUJOURDHUI))));
        ResoudrePermissionsGestionnaire resolution = resolution(lecture(Optional.of(ATTRIBUEES)), false);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "cheffe", horloge.aujourdhui()));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::partBudget).isEqualTo(new PartBudget.DuPrestataire(actuel));
    }
}
