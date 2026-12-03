package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Attribution;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Role;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AttributionDejaExistante;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CodeRoleDejaUtilise;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.SujetDejaInscrit;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AttributionId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PorteeAttribution;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Contrat des ports d'écriture des accès (MT-07), exécuté contre la doublure et contre Spring Data JPA / Hibernate (LSP, ADR 0009). */
public interface IdentiteRepositoryContrat {

    RoleRepository roles();

    UtilisateurRepository utilisateurs();

    AttributionRepository attributions();

    @Test
    default void doitRelireUnRoleEtSesPermissionsDansSonTenantSeulement() {
        // Arrange
        Role role = IdentiteFabrique.role(new LocataireId(UUID.randomUUID()), "pharmacienne-atb", "patient.lire",
                "organisation.lire");
        roles().ajouter(role);

        // Act
        Optional<Role> autreTenant = roles().charger(new LocataireId(UUID.randomUUID()), role.id());

        // Assert
        assertThat(roles().charger(role.locataire(), role.id())).contains(role);
        assertThat(autreTenant).isEmpty();
    }

    @Test
    default void doitRefuserUnCodeDeRoleDejaUtilise() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        roles().ajouter(IdentiteFabrique.role(locataire, "pharmacienne-atb", "patient.lire"));
        Role doublon = IdentiteFabrique.role(locataire, "pharmacienne-atb", "patient.creer");

        // Act & Assert
        assertThatExceptionOfType(CodeRoleDejaUtilise.class).isThrownBy(() -> roles().ajouter(doublon));
    }

    @Test
    default void doitRelireUnUtilisateurDesactive() {
        // Arrange
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(new LocataireId(UUID.randomUUID()), "jtremblay");
        utilisateurs().ajouter(utilisateur);
        utilisateur.desactiver();
        utilisateurs().mettreAJour(utilisateur);

        // Act
        Optional<Utilisateur> relu = utilisateurs().charger(utilisateur.locataire(), utilisateur.id());

        // Assert
        assertThat(relu).get().usingRecursiveComparison().isEqualTo(utilisateur);
    }

    @Test
    default void doitTrouverUnUtilisateurParSonSujetDansSonTenantSeulement() {
        // Arrange
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(new LocataireId(UUID.randomUUID()), "msavard");
        utilisateurs().ajouter(utilisateur);

        // Act
        Optional<Utilisateur> trouve = utilisateurs().parSujet(utilisateur.locataire(), new SujetUtilisateur("msavard"));

        // Assert
        assertThat(trouve).get().usingRecursiveComparison().isEqualTo(utilisateur);
        assertThat(utilisateurs().parSujet(new LocataireId(UUID.randomUUID()), new SujetUtilisateur("msavard"))).isEmpty();
        assertThat(utilisateurs().parSujet(utilisateur.locataire(), new SujetUtilisateur("inconnu"))).isEmpty();
    }

    @Test
    default void doitRefuserUnSujetDejaInscrit() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        utilisateurs().ajouter(IdentiteFabrique.utilisateur(locataire, "jtremblay"));
        Utilisateur doublon = IdentiteFabrique.utilisateur(locataire, "jtremblay");

        // Act & Assert
        assertThatExceptionOfType(SujetDejaInscrit.class).isThrownBy(() -> utilisateurs().ajouter(doublon));
    }

    @Test
    default void doitCompterLesSeulsUtilisateursActifsDuTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        utilisateurs().ajouter(IdentiteFabrique.utilisateur(locataire, "jtremblay"));
        Utilisateur desactive = IdentiteFabrique.utilisateur(locataire, "mgagnon");
        utilisateurs().ajouter(desactive);
        desactive.desactiver();
        utilisateurs().mettreAJour(desactive);
        utilisateurs().ajouter(IdentiteFabrique.utilisateur(new LocataireId(UUID.randomUUID()), "jtremblay"));

        // Act
        long actifs = utilisateurs().compterActifs(locataire);

        // Assert
        assertThat(actifs).isEqualTo(1);
    }

    @Test
    default void doitAjouterPuisRetirerUneAttribution() {
        // Arrange
        Attribution attribution = attribution(PorteeAttribution.toutLeTenant());
        attributions().ajouter(attribution);

        // Act
        attributions().retirer(attribution);

        // Assert
        assertThat(attributions().charger(attribution.locataire(), attribution.id())).isEmpty();
    }

    @Test
    default void doitRelireUneAttributionLimiteeAUneInstallation() {
        // Arrange
        Attribution attribution = attribution(PorteeAttribution.installation(UUID.randomUUID()));

        // Act
        attributions().ajouter(attribution);

        // Assert
        assertThat(attributions().charger(attribution.locataire(), attribution.id())).contains(attribution);
    }

    @Test
    default void doitRefuserUneAttributionEnDouble() {
        // Arrange
        Attribution attribution = attribution(PorteeAttribution.toutLeTenant());
        attributions().ajouter(attribution);
        Attribution doublon = new Attribution(new AttributionId(UUID.randomUUID()), attribution.locataire(),
                attribution.cible(), attribution.portee());

        // Act & Assert
        assertThatExceptionOfType(AttributionDejaExistante.class).isThrownBy(() -> attributions().ajouter(doublon));
    }

    private Attribution attribution(PorteeAttribution portee) {
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Role role = IdentiteFabrique.role(locataire, "pharmacienne-atb", "patient.lire");
        roles().ajouter(role);
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(locataire, "jtremblay");
        utilisateurs().ajouter(utilisateur);
        return utilisateur.attribuer(new AttributionId(UUID.randomUUID()), role, portee);
    }
}
