package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.FederationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.EtatJetonScimVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeRolesVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ProtectionAdministrationVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.JetonScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ProtectionAdministration;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PreuveSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat de {@link FederationLecture} (ADR 0111), exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface FederationLectureContrat extends ArrangementProvisionnement {

    FederationLecture federationLecture();

    @Test
    default void doitLireLEtatDuJetonSansJamaisSonEmpreinte() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Instant emis = Instant.now().truncatedTo(ChronoUnit.MICROS);
        jetons().remplacer(JetonScim.emettre(locataire, new SecretScim("c".repeat(43)), emis));

        // Act
        var etat = federationLecture().jeton(locataire);

        // Assert
        assertThat(etat).contains(new EtatJetonScimVue(emis));
        assertThat(federationLecture().jeton(new LocataireId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    default void doitLireLaProtectionDefinieDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        protections().enregistrer(new ProtectionAdministration(locataire, true, new PreuveSecondFacteur("c1")));

        // Act
        var protection = federationLecture().protection(locataire);

        // Assert
        assertThat(protection).contains(new ProtectionAdministrationVue(true, "c1"));
        assertThat(federationLecture().protection(new LocataireId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    default void doitPaginerLesGroupesParNomSansEgardALaCasseAvecMembresEtRoles() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UtilisateurId jeanne = compte(locataire, "jtremblay");
        UtilisateurId luc = compte(locataire, "lgagnon");
        RoleId cuisinier = role(locataire, "cuisinier");
        GroupeProvisionne cuisiniers = groupe(locataire, "cuisiniers", null, Set.of(jeanne, luc));
        cuisiniers.lierRoles(Set.of(cuisinier));
        groupes().mettreAJour(cuisiniers);
        GroupeProvisionne administration = groupe(locataire, "Administration", null, Set.of());
        groupe(locataire, "Bureau", null, Set.of(jeanne));
        groupe(new LocataireId(UUID.randomUUID()), "Autre tenant", null, Set.of());

        // Act
        Page<GroupeRolesVue> premiere = federationLecture().groupes(locataire, new Pagination(1, 2));

        // Assert
        assertThat(premiere.total()).isEqualTo(3);
        assertThat(premiere.elements()).extracting(GroupeRolesVue::nom).containsExactly("Administration", "Bureau");
        assertThat(premiere.elements().getFirst()).isEqualTo(new GroupeRolesVue(administration.id().valeur(), "Administration", 0,
                List.of()));
        assertThat(federationLecture().groupes(locataire, new Pagination(2, 2)).elements()).containsExactly(
                new GroupeRolesVue(cuisiniers.id().valeur(), "cuisiniers", 2, List.of(cuisinier.valeur())));
    }
}
