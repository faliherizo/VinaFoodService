package ca.vinaitsolution.vinafoodservice.identite.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ExceptionMetier;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne.Composition;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne.Description;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.JetonScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CompteProvisionneIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.GroupeProvisionneIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.NomGroupeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.NomUtilisateurDejaUtilise;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.SecondFacteurRequisPourProteger;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.TropDeMembresGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.TropDeRolesGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentifiantExterneScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentiteUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomAffiche;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomUtilisateurScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Jeton SCIM, comptes et groupes provisionnés (ENF-08, ENF-09, ADR 0111). */
class ProvisionnementDomaineTest {

    private static final LocataireId TENANT = new LocataireId(UUID.randomUUID());
    private static final SecretScim SECRET = new SecretScim("s".repeat(43));
    private static final Instant MAINTENANT = Instant.parse("2026-12-04T12:00:00Z");
    private static final Description CUISINIERS = new Description(new NomGroupe("Cuisiniers"), Optional.empty());
    private final UtilisateurId jeanne = new UtilisateurId(UUID.randomUUID());
    private final UtilisateurId paul = new UtilisateurId(UUID.randomUUID());

    private GroupeProvisionne groupe(Set<UtilisateurId> membres) {
        return GroupeProvisionne.creer(new GroupeProvisionneId(UUID.randomUUID()), TENANT, CUISINIERS, membres);
    }

    private static Set<UtilisateurId> utilisateurs(int nombre) {
        return IntStream.range(0, nombre).mapToObj(i -> new UtilisateurId(UUID.randomUUID())).collect(Collectors.toSet());
    }

    private static Set<RoleId> roles(int nombre) {
        return IntStream.range(0, nombre).mapToObj(i -> new RoleId(UUID.randomUUID())).collect(Collectors.toSet());
    }

    @Test
    void doitAuthentifierLeSeulSecretDuJetonEmis() {
        // Arrange
        JetonScim jeton = JetonScim.emettre(TENANT, SECRET, MAINTENANT);

        // Act
        boolean authentifie = jeton.authentifie(SECRET);

        // Assert
        assertThat(authentifie).isTrue();
        assertThat(jeton.authentifie(new SecretScim("t".repeat(43)))).isFalse();
        assertThat(jeton.emisLe()).isEqualTo(MAINTENANT);
    }

    static Stream<ThrowingCallable> partiesAbsentes() {
        JetonScim jeton = JetonScim.emettre(TENANT, SECRET, MAINTENANT);
        NomUtilisateurScim nom = new NomUtilisateurScim("jtremblay");
        IdentifiantExterneScim externe = new IdentifiantExterneScim("oid-1");
        UtilisateurId id = new UtilisateurId(UUID.randomUUID());
        return Stream.of(() -> new JetonScim(null, jeton.empreinte(), MAINTENANT), () -> new JetonScim(TENANT, null, MAINTENANT),
                () -> new JetonScim(TENANT, jeton.empreinte(), null), () -> new CompteProvisionne(null, TENANT, nom, externe),
                () -> new CompteProvisionne(id, null, nom, externe), () -> new CompteProvisionne(id, TENANT, null, externe),
                () -> new CompteProvisionne(id, TENANT, nom, null), () -> new Description(null, Optional.empty()),
                () -> new Description(new NomGroupe("x"), null),
                () -> GroupeProvisionne.creer(null, TENANT, CUISINIERS, Set.of()),
                () -> GroupeProvisionne.creer(new GroupeProvisionneId(UUID.randomUUID()), null, CUISINIERS, Set.of()),
                () -> GroupeProvisionne.creer(new GroupeProvisionneId(UUID.randomUUID()), TENANT, null, Set.of()));
    }

    @ParameterizedTest
    @MethodSource("partiesAbsentes")
    void doitExigerChaquePartie(ThrowingCallable creation) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(creation);
    }

    @Test
    void doitRenommerUnCompteSansChangerSonIdentifiantExterne() {
        // Arrange
        CompteProvisionne compte = new CompteProvisionne(jeanne, TENANT, new NomUtilisateurScim("jtremblay"),
                new IdentifiantExterneScim("oid-1"));

        // Act
        CompteProvisionne renomme = compte.renomme(new NomUtilisateurScim("jeanne.tremblay"));

        // Assert
        assertThat(renomme).isEqualTo(new CompteProvisionne(jeanne, TENANT, new NomUtilisateurScim("jeanne.tremblay"),
                new IdentifiantExterneScim("oid-1")));
    }

    @Test
    void doitRenommerLUtilisateurSansChangerSonSujet() {
        // Arrange
        Utilisateur utilisateur = Utilisateur.inscrire(jeanne, TENANT,
                new IdentiteUtilisateur(new SujetUtilisateur("jtremblay"), new NomAffiche("Jeanne")));

        // Act
        utilisateur.renommer(new NomAffiche("Jeanne Tremblay"));

        // Assert
        assertThat(utilisateur.identite()).isEqualTo(new IdentiteUtilisateur(new SujetUtilisateur("jtremblay"),
                new NomAffiche("Jeanne Tremblay")));
    }

    @Test
    void doitCreerUnGroupeAvecSesMembresEtSansRole() {
        // Act
        GroupeProvisionne groupe = groupe(Set.of(jeanne));

        // Assert
        assertThat(groupe.membres()).containsExactly(jeanne);
        assertThat(groupe.roles()).isEmpty();
        assertThat(groupe.description()).isEqualTo(CUISINIERS);
        assertThat(groupe.locataire()).isEqualTo(TENANT);
        assertThat(groupe.id()).isNotNull();
    }

    @Test
    void doitAjouterRetirerEtRemplacerDesMembres() {
        // Arrange
        GroupeProvisionne groupe = groupe(Set.of(jeanne));
        groupe.ajouterMembres(List.of(paul, jeanne));
        groupe.retirerMembres(List.of(jeanne));

        // Act
        groupe.remplacerMembres(List.of(jeanne));

        // Assert
        assertThat(groupe.membres()).containsExactly(jeanne);
    }

    @Test
    void doitRetirerUnMembre() {
        // Arrange
        GroupeProvisionne groupe = groupe(Set.of(jeanne, paul));

        // Act
        groupe.retirerMembres(List.of(paul));

        // Assert
        assertThat(groupe.membres()).containsExactly(jeanne);
    }

    @Test
    void doitRedecrireLeGroupe() {
        // Arrange
        GroupeProvisionne groupe = groupe(Set.of());
        Description nouvelle = new Description(new NomGroupe("Chefs"), Optional.of(new IdentifiantExterneScim("g-1")));

        // Act
        groupe.decrire(nouvelle);

        // Assert
        assertThat(groupe.description()).isEqualTo(nouvelle);
    }

    @Test
    void doitLierEtRemplacerLesRoles() {
        // Arrange
        GroupeProvisionne groupe = groupe(Set.of());
        groupe.lierRoles(roles(3));
        Set<RoleId> lies = roles(2);

        // Act
        groupe.lierRoles(lies);

        // Assert
        assertThat(groupe.roles()).isEqualTo(lies);
    }

    @Test
    void doitPlafonnerLesMembresALaCreation() {
        // Arrange
        Set<UtilisateurId> trop = utilisateurs(GroupeProvisionne.MEMBRES_MAXIMUM + 1);

        // Act & Assert
        assertThatExceptionOfType(TropDeMembresGroupe.class).isThrownBy(() -> groupe(trop));
    }

    @Test
    void doitPlafonnerLesMembresALAjout() {
        // Arrange
        Set<UtilisateurId> trop = utilisateurs(GroupeProvisionne.MEMBRES_MAXIMUM + 1);
        GroupeProvisionne groupe = groupe(Set.of());

        // Act & Assert
        assertThatExceptionOfType(TropDeMembresGroupe.class).isThrownBy(() -> groupe.ajouterMembres(trop));
    }

    @Test
    void doitPlafonnerLesMembresAuRemplacement() {
        // Arrange
        Set<UtilisateurId> trop = utilisateurs(GroupeProvisionne.MEMBRES_MAXIMUM + 1);
        GroupeProvisionne groupe = groupe(Set.of());

        // Act & Assert
        assertThatExceptionOfType(TropDeMembresGroupe.class).isThrownBy(() -> groupe.remplacerMembres(trop));
    }

    @Test
    void doitAdmettreExactementLePlafondDeMembres() {
        // Act
        GroupeProvisionne groupe = groupe(utilisateurs(GroupeProvisionne.MEMBRES_MAXIMUM));

        // Assert
        assertThat(groupe.membres()).hasSize(GroupeProvisionne.MEMBRES_MAXIMUM);
    }

    @Test
    void doitPlafonnerLesRolesLies() {
        // Arrange
        Set<RoleId> trop = roles(GroupeProvisionne.ROLES_MAXIMUM + 1);
        GroupeProvisionne groupe = groupe(Set.of());

        // Act & Assert
        assertThatExceptionOfType(TropDeRolesGroupe.class).isThrownBy(() -> groupe.lierRoles(trop));
    }

    @Test
    void doitPlafonnerLesRolesDUnGroupeReconstitue() {
        // Arrange
        Composition composition = new Composition(Set.of(), roles(GroupeProvisionne.ROLES_MAXIMUM + 1));
        GroupeProvisionneId id = new GroupeProvisionneId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(TropDeRolesGroupe.class).isThrownBy(() -> new GroupeProvisionne(id, TENANT, CUISINIERS, composition));
    }

    @Test
    void doitAdmettreExactementLePlafondDeRoles() {
        // Arrange
        GroupeProvisionne groupe = groupe(Set.of());

        // Act
        groupe.lierRoles(roles(GroupeProvisionne.ROLES_MAXIMUM));

        // Assert
        assertThat(groupe.roles()).hasSize(GroupeProvisionne.ROLES_MAXIMUM);
    }

    static Stream<Arguments> exceptions() {
        return Stream.of(Arguments.of(new CompteProvisionneIntrouvable(), RessourceIntrouvable.class, "identite.scim.utilisateur-introuvable"),
                Arguments.of(new GroupeProvisionneIntrouvable(), RessourceIntrouvable.class, "identite.scim.groupe-introuvable"),
                Arguments.of(new NomGroupeDejaUtilise(), ConflitMetier.class, "identite.scim.groupe-deja-existant"),
                Arguments.of(new NomUtilisateurDejaUtilise(), ConflitMetier.class, "identite.scim.utilisateur-deja-existant"),
                Arguments.of(new TropDeMembresGroupe(), RegleMetierViolee.class, "identite.scim.trop-de-membres"),
                Arguments.of(new TropDeRolesGroupe(), RegleMetierViolee.class, "identite.scim.trop-de-roles"),
                Arguments.of(new SecondFacteurRequisPourProteger(), RegleMetierViolee.class, "identite.protection.second-facteur-requis"));
    }

    @ParameterizedTest
    @MethodSource("exceptions")
    void doitPorterSonCodeEtSaNature(ExceptionMetier exception, Class<?> nature, String code) {
        // Act
        String porte = exception.code();

        // Assert
        assertThat(porte).isEqualTo(code);
        assertThat(exception).isInstanceOf(nature);
    }
}
