package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.critere.CriteresScim;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ProvisionnementLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeProvisionneVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurProvisionneVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat de {@link ProvisionnementLecture} (ADR 0111), exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface ProvisionnementLectureContrat extends ArrangementProvisionnement {

    ProvisionnementLecture provisionnementLecture();

    private static CriteresScim egalite(String attribut, String valeur) {
        return new CriteresScim(Optional.of(new CriteresScim.Egalite(attribut, valeur)), 1, 100);
    }

    @Test
    default void doitLireUnCompteProvisionneDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UtilisateurId jeanne = compte(locataire, "jtremblay");
        Utilisateur nonProvisionne = IdentiteFabrique.utilisateur(locataire, "manuel");
        utilisateurs().ajouter(nonProvisionne);

        // Act
        Optional<UtilisateurProvisionneVue> lu = provisionnementLecture().utilisateur(locataire, jeanne);

        // Assert
        assertThat(lu).contains(new UtilisateurProvisionneVue(jeanne.valeur(), "jtremblay", "Jeanne Tremblay", "oid-jtremblay", true));
        assertThat(provisionnementLecture().utilisateur(new LocataireId(UUID.randomUUID()), jeanne)).isEmpty();
        assertThat(provisionnementLecture().utilisateur(locataire, nonProvisionne.id())).isEmpty();
    }

    @Test
    default void doitTrancherLesComptesParNomSansEgardALaCasse() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        compte(locataire, "chloe");
        compte(locataire, "Agnes");
        compte(locataire, "bruno");

        // Act
        Page<UtilisateurProvisionneVue> page = provisionnementLecture().utilisateurs(locataire, new CriteresScim(Optional.empty(), 2, 2));

        // Assert
        assertThat(page.total()).isEqualTo(3);
        assertThat(page.page()).isEqualTo(2);
        assertThat(page.elements()).extracting(UtilisateurProvisionneVue::nomUtilisateur).containsExactly("bruno", "chloe");
    }

    @Test
    default void doitFiltrerLesComptesParNomSansEgardALaCasseOuParIdentifiantExterne() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UtilisateurId jeanne = compte(locataire, "jtremblay");
        compte(locataire, "lgagnon");

        // Act
        Page<UtilisateurProvisionneVue> parNom = provisionnementLecture().utilisateurs(locataire, egalite("userName", "JTremblay"));

        // Assert
        assertThat(parNom.elements()).extracting(UtilisateurProvisionneVue::id).containsExactly(jeanne.valeur());
        assertThat(provisionnementLecture().utilisateurs(locataire, egalite("externalId", "oid-lgagnon")).elements())
                .extracting(UtilisateurProvisionneVue::nomUtilisateur).containsExactly("lgagnon");
        assertThat(provisionnementLecture().utilisateurs(locataire, egalite("externalId", "OID-LGAGNON")).total()).isZero();
    }

    @Test
    default void doitLireUnGroupeEtSesMembresDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UtilisateurId jeanne = compte(locataire, "jtremblay");
        GroupeProvisionne cuisiniers = groupe(locataire, "Cuisiniers", "g-1", Set.of(jeanne));

        // Act
        Optional<GroupeProvisionneVue> lu = provisionnementLecture().groupe(locataire, cuisiniers.id());

        // Assert
        assertThat(lu).contains(new GroupeProvisionneVue(cuisiniers.id().valeur(), "Cuisiniers", Optional.of("g-1"),
                List.of(jeanne.valeur())));
        assertThat(provisionnementLecture().groupe(new LocataireId(UUID.randomUUID()), cuisiniers.id())).isEmpty();
    }

    @Test
    default void doitFiltrerEtTrancherLesGroupes() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        groupe(locataire, "cuisiniers", "g-1", Set.of());
        groupe(locataire, "Bureau", null, Set.of());
        groupe(locataire, "Administration", "g-3", Set.of());

        // Act
        Page<GroupeProvisionneVue> parNom = provisionnementLecture().groupes(locataire, egalite("displayName", "CUISINIERS"));

        // Assert
        assertThat(parNom.elements()).extracting(GroupeProvisionneVue::identifiantExterne).containsExactly(Optional.of("g-1"));
        assertThat(provisionnementLecture().groupes(locataire, egalite("externalId", "g-3")).elements())
                .extracting(GroupeProvisionneVue::nom).containsExactly("Administration");
        assertThat(provisionnementLecture().groupes(locataire, new CriteresScim(Optional.empty(), 1, 2)).elements())
                .extracting(GroupeProvisionneVue::nom).containsExactly("Administration", "Bureau");
    }
}
