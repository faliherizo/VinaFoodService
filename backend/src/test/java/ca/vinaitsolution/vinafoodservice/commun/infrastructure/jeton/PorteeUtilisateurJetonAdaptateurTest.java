package ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.jeton.adaptateur.PorteeUtilisateurJetonAdaptateur;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** MT-07 : portée lue dans les permissions résolues ; sans elles, aucune installation (échec fermé). */
class PorteeUtilisateurJetonAdaptateurTest {

    private static final UUID HULL = UUID.randomUUID();
    private final PorteeUtilisateurJetonAdaptateur portee = new PorteeUtilisateurJetonAdaptateur();

    @AfterEach
    void viderLeContexte() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void doitNeRienAutoriserSansAuthentification() {
        // Act
        Optional<Set<UUID>> autorisees = portee.installationsAutorisees("organisation.lire");

        // Assert
        assertThat(autorisees).contains(Set.of());
    }

    @Test
    void doitNeRienAutoriserSansPermissionsResolues() {
        // Arrange
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("sujet", "jeton"));

        // Act
        Optional<Set<UUID>> autorisees = portee.installationsAutorisees("organisation.lire");

        // Assert
        assertThat(autorisees).contains(Set.of());
    }

    @Test
    void doitLimiterAuxInstallationsDesPermissionsResolues() {
        // Arrange
        TestingAuthenticationToken authentification = new TestingAuthenticationToken("sujet", "jeton");
        authentification.setDetails(new PermissionsEffectivesVue(Set.of(), Map.of("organisation.lire", Set.of(HULL))));
        SecurityContextHolder.getContext().setAuthentication(authentification);

        // Act
        boolean autorise = portee.autorise("organisation.lire", HULL.toString());

        // Assert
        assertThat(autorise).isTrue();
        assertThat(portee.autorise("organisation.lire", UUID.randomUUID().toString())).isFalse();
    }

    @Test
    void doitPublierLeFournisseurRattacheDesPermissionsResolues() {
        // Arrange
        UUID fournisseur = UUID.randomUUID();
        TestingAuthenticationToken authentification = new TestingAuthenticationToken("sujet", "jeton");
        authentification.setDetails(new PermissionsEffectivesVue(Set.of(), Map.of("tarification.lire", Set.of()))
                .rattacheesAuFournisseur(fournisseur));
        SecurityContextHolder.getContext().setAuthentication(authentification);

        // Act
        Optional<String> rattache = portee.fournisseurRattache();

        // Assert
        assertThat(rattache).contains(fournisseur.toString());
    }

    @Test
    void doitNeRattacherAucunFournisseurSansPermissionsResolues() {
        // Arrange
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("sujet", "jeton"));

        // Act
        Optional<String> rattache = portee.fournisseurRattache();

        // Assert
        assertThat(rattache).isEmpty();
    }

    @Test
    void doitDireDetenueUnePermissionQuiNeVautSurAucunSite() {
        // Arrange
        TestingAuthenticationToken authentification = new TestingAuthenticationToken("sujet", "jeton");
        authentification.setDetails(new PermissionsEffectivesVue(Set.of(), Map.of("tarification.lire", Set.of())));
        SecurityContextHolder.getContext().setAuthentication(authentification);

        // Act
        boolean detenue = portee.detient("tarification.lire");

        // Assert
        assertThat(detenue).isTrue();
    }

    @Test
    void doitDireNonDetenueUnePermissionAbsente() {
        // Arrange
        TestingAuthenticationToken authentification = new TestingAuthenticationToken("sujet", "jeton");
        authentification.setDetails(new PermissionsEffectivesVue(Set.of("tarification.lire"), Map.of()));
        SecurityContextHolder.getContext().setAuthentication(authentification);

        // Act
        boolean detenue = portee.detient("tarification.charger");

        // Assert
        assertThat(detenue).isFalse();
    }

    @Test
    void doitNeRienDetenirSansPermissionsResolues() {
        // Act
        boolean detenue = portee.detient("tarification.lire");

        // Assert
        assertThat(detenue).isFalse();
    }

    @Test
    void doitPublierLaPartDuPrestataireRattacheDesPermissionsResolues() {
        // Arrange
        UUID prestataire = UUID.randomUUID();
        TestingAuthenticationToken authentification = new TestingAuthenticationToken("sujet", "jeton");
        authentification.setDetails(new PermissionsEffectivesVue(Set.of(), Map.of("finance.budget.lire", Set.of()))
                .rattacheesAuPrestataire(prestataire));
        SecurityContextHolder.getContext().setAuthentication(authentification);

        // Act
        PartBudget part = portee.partBudget();

        // Assert
        assertThat(part).isEqualTo(new PartBudget.DuPrestataire(prestataire));
    }

    @Test
    void doitDonnerLeSiteEntierAuDonneurDOrdre() {
        // Arrange
        TestingAuthenticationToken authentification = new TestingAuthenticationToken("sujet", "jeton");
        authentification.setDetails(new PermissionsEffectivesVue(Set.of("finance.budget.lire"), Map.of()).duDonneurDOrdre());
        SecurityContextHolder.getContext().setAuthentication(authentification);

        // Act
        PartBudget part = portee.partBudget();

        // Assert
        assertThat(part).isEqualTo(new PartBudget.SiteEntier());
    }

    @Test
    void doitNeDonnerAucunePartAuFournisseur() {
        // Arrange
        TestingAuthenticationToken authentification = new TestingAuthenticationToken("sujet", "jeton");
        authentification.setDetails(new PermissionsEffectivesVue(Set.of("finance.budget.lire"), Map.of())
                .rattacheesAuFournisseur(UUID.randomUUID()));
        SecurityContextHolder.getContext().setAuthentication(authentification);

        // Act
        PartBudget part = portee.partBudget();

        // Assert
        assertThat(part).isEqualTo(new PartBudget.Aucune());
    }

    @Test
    void doitNeDonnerAucunePartAvecUnJetonSansPermissionsResolues() {
        // Arrange
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken("sujet", "jeton"));

        // Act
        PartBudget part = portee.partBudget();

        // Assert
        assertThat(part).isEqualTo(new PartBudget.Aucune());
    }

    @Test
    void doitNeDonnerAucunePartSansContexteDeSecurite() {
        // Arrange
        SecurityContextHolder.clearContext();

        // Act
        PartBudget part = portee.partBudget();

        // Assert
        assertThat(part).isEqualTo(new PartBudget.Aucune());
    }
}
