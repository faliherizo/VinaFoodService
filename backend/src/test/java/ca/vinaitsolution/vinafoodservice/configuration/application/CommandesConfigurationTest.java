package ca.vinaitsolution.vinafoodservice.configuration.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.DefinirTableauDeBordCommande;
import ca.vinaitsolution.vinafoodservice.configuration.application.commande.gestionnaire.DefinirTableauDeBordGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.port.PermissionsCourantes;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.LireSessionRequete;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.LireTableauDeBordRequete;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.gestionnaire.LireSessionGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.gestionnaire.LireTableauDeBordGestionnaire;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.SessionVue;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.TableauDeBordVue;
import ca.vinaitsolution.vinafoodservice.configuration.application.service.CompositionDuProfil;
import ca.vinaitsolution.vinafoodservice.configuration.doublure.ProfilsCompositionMemoire;
import ca.vinaitsolution.vinafoodservice.configuration.doublure.RolesFixes;
import ca.vinaitsolution.vinafoodservice.configuration.doublure.TableauDeBordMemoire;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Session et tableau de bord (MT-06 a) : composition du tenant, vue adaptée aux permissions, refus par champ. */
class CommandesConfigurationTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final TableauDeBordMemoire memoire = new TableauDeBordMemoire();
    private final ProfilsCompositionMemoire profils = new ProfilsCompositionMemoire();
    private final RolesFixes roles = new RolesFixes();
    private final PermissionsCourantes chef = new PermissionsCourantes() {
        @Override
        public String sujet() {
            return "chef-1";
        }

        @Override
        public Set<String> permissions() {
            return Set.of("inventaire.lire", "catalogue.lire");
        }
    };

    @Test
    void doitComposerLeTableauDuTenantEtNeMontrerQueLesIndicateursPermis() {
        // Arrange
        definir(List.of("PRESENCES_PREVUES", "VALEUR_INVENTAIRE"));

        // Act
        Optional<SessionVue> session = new LireSessionGestionnaire(new CompositionDuProfil(profils, memoire, roles), chef).traiter(new LireSessionRequete(locataire));

        // Assert
        assertThat(session).contains(new SessionVue("chef-1", List.of("catalogue.lire", "inventaire.lire"), List.of("VALEUR_INVENTAIRE")));
    }

    @Test
    void doitProposerLaCompositionParDefautSansConfiguration() {
        // Act
        Optional<TableauDeBordVue> vue = new LireTableauDeBordGestionnaire(memoire, profils, roles).traiter(new LireTableauDeBordRequete(locataire));

        // Assert
        assertThat(vue).get().satisfies(tableau -> {
            assertThat(tableau.estParDefaut()).isTrue();
            assertThat(tableau.indicateurs()).hasSize(9).doesNotContain("BUDGET");
            assertThat(tableau.disponibles()).hasSize(10).endsWith("BUDGET");
        });
        assertThat(new LireSessionGestionnaire(new CompositionDuProfil(profils, memoire, roles), chef).traiter(new LireSessionRequete(locataire))).get()
                .extracting(SessionVue::indicateurs).asInstanceOf(InstanceOfAssertFactories.LIST).containsExactly("VALEUR_INVENTAIRE", "DENREES_A_SURVEILLER", "ALERTES");
    }

    @Test
    void doitIndiquerUneCompositionPropreAuTenant() {
        // Arrange
        definir(List.of("CYCLES_EN_VALIDATION"));

        // Act
        Optional<TableauDeBordVue> vue = new LireTableauDeBordGestionnaire(memoire, profils, roles).traiter(new LireTableauDeBordRequete(locataire));

        // Assert
        assertThat(vue).get().satisfies(tableau -> {
            assertThat(tableau.estParDefaut()).isFalse();
            assertThat(tableau.indicateurs()).containsExactly("CYCLES_EN_VALIDATION");
        });
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalides")
    void doitRefuserUneCompositionInvalide(List<String> indicateurs, String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> definir(indicateurs))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("indicateurs", code));
    }

    static Stream<Arguments> invalides() {
        return Stream.of(Arguments.of(List.of("METEO"), "configuration.tableau.indicateur-inconnu"),
                Arguments.of(List.of(), "configuration.tableau.nombre-invalide"),
                Arguments.of(Collections.nCopies(13, "CYCLES_EN_VALIDATION"), "configuration.tableau.nombre-invalide"),
                Arguments.of(List.of("CYCLES_EN_VALIDATION", "CYCLES_EN_VALIDATION"), "configuration.tableau.indicateur-en-double"));
    }

    private void definir(List<String> indicateurs) {
        new DefinirTableauDeBordGestionnaire(memoire).traiter(new DefinirTableauDeBordCommande(locataire, indicateurs, new Acteur("admin")));
    }
}
