package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PersonnesHabilitees;
import ca.vinaitsolution.vinafoodservice.commun.application.port.SessionsLocales;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.critere.CriteresScim;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AccesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AppartenanceOrganisationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.FederationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ProvisionnementLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeProvisionneVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeRolesVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.GroupeProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.JetonScimRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ProtectionAdministrationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.doublure.ArrangementProvisionnement;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Nombre de requêtes de l'identité (VF-67, ENF-12) : le chemin joué à chaque appel n'en compte pas une de plus qu'avant la migration ;
 * une liste de groupes n'en joue pas une par groupe.
 */
class RequetesIdentitePostgresTest extends IntegrationPostgres implements ArrangementProvisionnement {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());

    @Autowired
    private JetonScimRepository jetons;
    @Autowired
    private CompteProvisionneRepository comptes;
    @Autowired
    private GroupeProvisionneRepository groupes;
    @Autowired
    private ProtectionAdministrationRepository protections;
    @Autowired
    private UtilisateurRepository utilisateurs;
    @Autowired
    private RoleRepository roles;
    @Autowired
    private SessionsLocales sessions;
    @Autowired
    private AccesLecture acces;
    @Autowired
    private AppartenanceOrganisationLecture appartenances;
    @Autowired
    private PersonnesHabilitees habilitees;
    @Autowired
    private FederationLecture federation;
    @Autowired
    private ProvisionnementLecture provisionnement;
    @Autowired
    private EntityManagerFactory fabrique;

    private Statistics mesures;

    @BeforeEach
    void mesurerLesRequetes() {
        mesures = fabrique.unwrap(SessionFactory.class).getStatistics();
        mesures.setStatisticsEnabled(true);
    }

    @AfterEach
    void arreterLaMesure() {
        mesures.setStatisticsEnabled(false);
    }

    @ParameterizedTest
    @ValueSource(strings = {"locale", "annuaire"})
    void doitVerifierUneSessionEnUneRequete(String methode) {
        // Arrange
        mesures.clear();

        // Act
        boolean enVigueur = sessions.estEnVigueur(locataire, "inconnu", methode, 0);

        // Assert
        assertThat(enVigueur).isFalse();
        assertThat(mesures.getPrepareStatementCount()).isOne();
    }

    /** Personne, attributions, rôles, permissions du rôle : quatre requêtes, comme avant la migration. */
    @Test
    void doitResoudreLesPermissionsSansRequeteDePlus() {
        // Arrange
        Jetons.porteur(locataire.valeur(), "menu.lire");
        mesures.clear();

        // Act
        var permissions = acces.permissionsDe(locataire, Jetons.sujet("menu.lire"));

        // Assert
        assertThat(permissions).isPresent();
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(4);
    }

    @Test
    void doitLireLOrganisationDuSujetEnUneRequete() {
        // Arrange
        mesures.clear();

        // Act
        var organisation = appartenances.cibleDuSujet(locataire, "inconnu", LocalDate.of(2026, 7, 1));

        // Assert
        assertThat(organisation).isEmpty();
        assertThat(mesures.getPrepareStatementCount()).isOne();
    }

    @Test
    void doitListerLesGroupesEtLeursMembresSansUneRequeteParGroupe() {
        // Arrange
        UtilisateurId membre = compte(locataire, "jtremblay");
        IntStream.range(0, 12).forEach(rang -> groupe(locataire, "Groupe %02d".formatted(rang), null, Set.of(membre)));
        mesures.clear();

        // Act
        Page<GroupeProvisionneVue> page = provisionnement.groupes(locataire, new CriteresScim(Optional.empty(), 1, 100));

        // Assert
        assertThat(page.elements()).hasSize(12).allSatisfy(groupe -> assertThat(groupe.membres()).containsExactly(membre.valeur()));
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(3);
    }

    @Test
    void doitListerLesGroupesEtLeursRolesSansUneRequeteParGroupe() {
        // Arrange
        RoleId role = role(locataire, "cuisinier");
        IntStream.range(0, 12).forEach(rang -> {
            GroupeProvisionne groupe = groupe(locataire, "Groupe %02d".formatted(rang), null, Set.of());
            groupe.lierRoles(Set.of(role));
            groupes.mettreAJour(groupe);
        });
        mesures.clear();

        // Act
        Page<GroupeRolesVue> page = federation.groupes(locataire, new Pagination(1, 10));

        // Assert
        assertThat(page.total()).isEqualTo(12);
        assertThat(page.elements()).hasSize(10).allSatisfy(groupe -> assertThat(groupe.roleIds()).containsExactly(role.valeur()));
        assertThat(mesures.getPrepareStatementCount()).isEqualTo(3);
    }

    @Test
    void doitRendreUnePageVideEtLeTotalAuDelaDuDernierGroupe() {
        // Arrange
        groupe(locataire, "Seul", null, Set.of());

        // Act
        Page<GroupeRolesVue> page = federation.groupes(locataire, new Pagination(3, 10));

        // Assert
        assertThat(page).isEqualTo(new Page<>(List.of(), 3, 10, 1));
    }

    /** SCIM : premier rang au-delà du dernier groupe, ou aucune ressource demandée ({@code count=0}, qui ne veut que le total). */
    @ParameterizedTest
    @CsvSource({"30, 10", "1, 0"})
    void doitRendreUneTrancheScimVideEtLeTotal(int debut, int nombre) {
        // Arrange
        groupe(locataire, "Seul", null, Set.of());

        // Act
        Page<GroupeProvisionneVue> tranche = provisionnement.groupes(locataire, new CriteresScim(Optional.empty(), debut, nombre));

        // Assert
        assertThat(tranche).isEqualTo(new Page<>(List.of(), debut, nombre, 1));
    }

    @Test
    void doitRendreUnePageVideEtLeTotalAuDelaDeLaDernierePersonneHabilitee() {
        // Arrange
        Jetons.porteur(locataire.valeur(), "menu.lire");

        // Act
        var page = habilitees.detenant(locataire, "menu.lire", new Pagination(5, 20));

        // Assert
        assertThat(page.elements()).isEmpty();
        assertThat(page.total()).isOne();
    }

    @Override
    public JetonScimRepository jetons() {
        return jetons;
    }

    @Override
    public CompteProvisionneRepository comptes() {
        return comptes;
    }

    @Override
    public GroupeProvisionneRepository groupes() {
        return groupes;
    }

    @Override
    public ProtectionAdministrationRepository protections() {
        return protections;
    }

    @Override
    public UtilisateurRepository utilisateurs() {
        return utilisateurs;
    }

    @Override
    public RoleRepository roles() {
        return roles;
    }
}
