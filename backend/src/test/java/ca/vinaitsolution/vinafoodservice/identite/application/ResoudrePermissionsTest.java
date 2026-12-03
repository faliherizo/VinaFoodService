package ca.vinaitsolution.vinafoodservice.identite.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AccesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ResoudrePermissionsRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ResoudrePermissionsGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.AttributionVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.RoleVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** MT-07, règle 4 et CA-5 : rôles attribués, plus l'administration des accès pour l'administrateur initial, sans plus. */
class ResoudrePermissionsTest {

    private static final LocataireId LOCATAIRE = new LocataireId(UUID.randomUUID());
    private static final UUID HULL = UUID.randomUUID();
    private static final PermissionsEffectivesVue ATTRIBUEES = new PermissionsEffectivesVue(Set.of("patient.lire"),
            Map.of("organisation.lire", Set.of(HULL)));

    @Test
    void doitRendreLesPermissionsAttribuees() {
        // Arrange
        ResoudrePermissionsGestionnaire resolution = new ResoudrePermissionsGestionnaire(lecture(Optional.of(ATTRIBUEES)),
                registre(false));

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j"));

        // Assert
        assertThat(permissions).contains(ATTRIBUEES);
    }

    @Test
    void doitDonnerALAdministrateurInitialLAdministrationDesAccesSeulement() {
        // Arrange
        ResoudrePermissionsGestionnaire resolution = new ResoudrePermissionsGestionnaire(lecture(Optional.empty()),
                registre(true));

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
                registre(true));

        // Act
        Optional<PermissionsEffectivesVue> permissions = resolution.traiter(new ResoudrePermissionsRequete(LOCATAIRE, "j"));

        // Assert
        assertThat(permissions).get().satisfies(effectives -> {
            assertThat(effectives.toutLeTenant()).containsExactlyInAnyOrder("patient.lire", "identite.lire",
                    "identite.administrer");
            assertThat(effectives.installationsAutorisees("organisation.lire")).contains(Set.of(HULL));
            assertThat(effectives.installationsAutorisees("patient.lire")).isEmpty();
        });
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
}
