package ca.vinaitsolution.vinafoodservice.identite.application;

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
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AppartenanceOrganisationMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.OrganisationsPartenairesFixes;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * MT-07, règle 4 et CA-5 : rôles attribués, plus l'administration des accès pour l'administrateur initial, sans plus ;
 * VF-01c : un utilisateur d'une organisation partenaire n'a de portée que sur les sites qu'elle dessert aujourd'hui.
 */
class ResoudrePermissionsTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final UUID HULL = UUID.randomUUID();
    private static final UUID CAMP = UUID.randomUUID();
    private static final PermissionsEffectivesVue ATTRIBUEES = new PermissionsEffectivesVue(Set.of("recette.lire"),
            Map.of("organisation.lire", Set.of(HULL)));

    private final AppartenanceOrganisationMemoire appartenances = new AppartenanceOrganisationMemoire();
    private final OrganisationsPartenairesFixes organisations = new OrganisationsPartenairesFixes();

    @Test
    void doitRendreLesPermissionsAttribuees() {
        // Arrange
        ResoudrePermissionsGestionnaire resolution = new ResoudrePermissionsGestionnaire(lecture(Optional.of(ATTRIBUEES)),
                registre(false), appartenances, organisations);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j"));

        // Assert
        assertThat(permissions).contains(ATTRIBUEES.duDonneurDOrdre());
    }

    @Test
    void doitNeDonnerAucunePartDuBudgetALAdministrateurInitialSansAttribution() {
        // Arrange
        ResoudrePermissionsGestionnaire resolution = new ResoudrePermissionsGestionnaire(lecture(Optional.empty()),
                registre(true), appartenances, organisations);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j"));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::partBudget).isEqualTo(new PartBudget.Aucune());
    }

    @Test
    void doitDonnerALAdministrateurInitialLAdministrationDesAccesSeulement() {
        // Arrange
        ResoudrePermissionsGestionnaire resolution = new ResoudrePermissionsGestionnaire(lecture(Optional.empty()),
                registre(true), appartenances, organisations);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j"));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::toutesPortees)
                .isEqualTo(Set.of("identite.lire", "identite.administrer"));
    }

    @Test
    void doitCumulerLesRolesDeLAdministrateurInitial() {
        // Arrange
        ResoudrePermissionsGestionnaire resolution = new ResoudrePermissionsGestionnaire(lecture(Optional.of(ATTRIBUEES)),
                registre(true), appartenances, organisations);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j"));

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
        ResoudrePermissionsGestionnaire resolution = new ResoudrePermissionsGestionnaire(lecture(Optional.of(ATTRIBUEES)),
                registre(false), appartenances, organisations);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j"));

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
        ResoudrePermissionsGestionnaire resolution = new ResoudrePermissionsGestionnaire(lecture(Optional.of(ATTRIBUEES)),
                registre(false), appartenances, organisations);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j"));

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
        ResoudrePermissionsGestionnaire resolution = new ResoudrePermissionsGestionnaire(lecture(Optional.of(ATTRIBUEES)),
                registre(false), appartenances, organisations);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j"));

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
        ResoudrePermissionsGestionnaire resolution = new ResoudrePermissionsGestionnaire(lecture(Optional.of(ATTRIBUEES)),
                registre(false), appartenances, organisations);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j"));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::fournisseur).isEqualTo(Optional.empty());
    }

    @Test
    void doitNeRattacherAucunFournisseurAUnUtilisateurDuDonneurDOrdre() {
        // Arrange
        ResoudrePermissionsGestionnaire resolution = new ResoudrePermissionsGestionnaire(lecture(Optional.of(ATTRIBUEES)),
                registre(false), appartenances, organisations);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "k"));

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
        ResoudrePermissionsGestionnaire resolution = new ResoudrePermissionsGestionnaire(lecture(Optional.of(administrateur)),
                registre(false), appartenances, organisations);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j"));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::toutesPortees).isEqualTo(Set.of("organisation.lire"));
    }

    @Test
    void doitLaisserLAdministrationDesAccesAuTenantPourLAdministrateurInitialRattache() {
        // Arrange
        UUID prestataire = rattacher("j");
        organisations.inscrire(LOCATAIRE, prestataire, Set.of(CAMP));
        ResoudrePermissionsGestionnaire resolution = new ResoudrePermissionsGestionnaire(lecture(Optional.of(ATTRIBUEES)),
                registre(true), appartenances, organisations);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j"));

        // Assert
        assertThat(permissions).get().satisfies(effectives -> {
            assertThat(effectives.toutLeTenant()).containsExactlyInAnyOrder("identite.lire", "identite.administrer");
            assertThat(effectives.installationsAutorisees("recette.lire")).contains(Set.of(CAMP));
        });
    }

    private UUID rattacher(String sujet) {
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(LOCATAIRE, sujet);
        appartenances.connaitre(utilisateur);
        UUID organisation = UUID.randomUUID();
        appartenances.enregistrer(new AppartenanceOrganisation(LOCATAIRE, utilisateur.id(), new OrganisationPartenaireId(organisation)));
        return organisation;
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
        ResoudrePermissionsGestionnaire resolution = new ResoudrePermissionsGestionnaire(lecture(Optional.of(ATTRIBUEES)),
                registre(false), appartenances, organisations);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j"));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::rattachement)
                .isEqualTo(new PermissionsEffectivesVue.Rattachement.Prestataire(prestataire));
    }

    @Test
    void doitRattacherAuSeulFournisseurUnUtilisateurDUnFournisseur() {
        // Arrange
        UUID fournisseur = rattacher("j");
        organisations.inscrireFournisseur(LOCATAIRE, fournisseur);
        ResoudrePermissionsGestionnaire resolution = new ResoudrePermissionsGestionnaire(lecture(Optional.of(ATTRIBUEES)),
                registre(false), appartenances, organisations);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j"));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::rattachement)
                .isEqualTo(new PermissionsEffectivesVue.Rattachement.Fournisseur(fournisseur));
    }

    @Test
    void doitNeRattacherAucuneOrganisationAUnUtilisateurDuDonneurDOrdre() {
        // Arrange
        ResoudrePermissionsGestionnaire resolution = new ResoudrePermissionsGestionnaire(lecture(Optional.of(ATTRIBUEES)),
                registre(false), appartenances, organisations);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "k"));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::rattachement)
                .isEqualTo(new PermissionsEffectivesVue.Rattachement.Aucun());
    }

    @Test
    void doitRattacherAUnPrestataireSansSiteLUtilisateurDUneOrganisationDisparue() {
        // Arrange
        UUID disparue = rattacher("j");
        ResoudrePermissionsGestionnaire resolution = new ResoudrePermissionsGestionnaire(lecture(Optional.of(ATTRIBUEES)),
                registre(false), appartenances, organisations);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j"));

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
        ResoudrePermissionsGestionnaire resolution = new ResoudrePermissionsGestionnaire(lecture(Optional.of(ATTRIBUEES)),
                registre(true), appartenances, organisations);

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j"));

        // Assert
        assertThat(permissions).get().extracting(PermissionsEffectivesVue::rattachement)
                .isEqualTo(new PermissionsEffectivesVue.Rattachement.Prestataire(prestataire));
    }
}
