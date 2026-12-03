package ca.vinaitsolution.vinafoodservice.identite.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Attribution;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Role;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurDejaActif;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurDejaDesactive;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AttributionId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeRole;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomAffiche;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomRole;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PermissionsRole;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PorteeAttribution;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Invariants des rôles, utilisateurs et attributions (MT-07, règles 1 à 3). */
class IdentiteDomaineTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final Utilisateur utilisateur = IdentiteFabrique.utilisateur(locataire, "jtremblay");
    private final Role role = IdentiteFabrique.role(locataire, "pharmacienne-atb", "patient.lire");

    @Test
    void doitNaitreActif() {
        // Act
        boolean actif = utilisateur.estActif();

        // Assert
        assertThat(actif).isTrue();
    }

    @Test
    void doitSeDesactiverPuisSeReactiver() {
        // Arrange
        utilisateur.desactiver();

        // Act
        utilisateur.reactiver();

        // Assert
        assertThat(utilisateur.estActif()).isTrue();
    }

    @Test
    void doitRefuserDeDesactiverDeuxFois() {
        // Arrange
        utilisateur.desactiver();

        // Act & Assert
        assertThatExceptionOfType(UtilisateurDejaDesactive.class).isThrownBy(utilisateur::desactiver);
    }

    @Test
    void doitRefuserDeReactiverUnUtilisateurActif() {
        // Act & Assert
        assertThatExceptionOfType(UtilisateurDejaActif.class).isThrownBy(utilisateur::reactiver);
    }

    @Test
    void doitAttribuerUnRoleDuTenantPourUneInstallation() {
        // Arrange
        UUID hull = UUID.randomUUID();

        // Act
        Attribution attribution = utilisateur.attribuer(new AttributionId(UUID.randomUUID()), role,
                PorteeAttribution.installation(hull));

        // Assert
        assertThat(attribution.cible()).isEqualTo(new Attribution.Cible(utilisateur.id(), role.id()));
        assertThat(attribution.locataire()).isEqualTo(locataire);
        assertThat(attribution.portee().installation()).contains(hull);
        assertThat(attribution.portee().estToutLeTenant()).isFalse();
    }

    @Test
    void doitRefuserLeRoleDUnAutreTenant() {
        // Arrange
        Role etranger = IdentiteFabrique.role(new LocataireId(UUID.randomUUID()), "pharmacienne-atb", "patient.lire");
        AttributionId id = new AttributionId(UUID.randomUUID());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> utilisateur.attribuer(id, etranger,
                PorteeAttribution.toutLeTenant()));
    }

    @Test
    void doitPorterSurToutLeTenantSansInstallation() {
        // Act
        PorteeAttribution portee = PorteeAttribution.toutLeTenant();

        // Assert
        assertThat(portee.estToutLeTenant()).isTrue();
    }

    @Test
    void doitSavoirQuelleSPermissionsLeRoleAccorde() {
        // Act
        boolean accorde = role.permissions().contient("patient.lire");

        // Assert
        assertThat(accorde).isTrue();
        assertThat(role.permissions().contient("patient.creer")).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "plateforme.locataires.lire", "patient.lire,plateforme.locataires.administrer"})
    void doitRefuserDesPermissionsVidesOuDePlateforme(String codes) {
        // Arrange
        Set<String> permissions = codes.isEmpty() ? Set.of() : Set.of(codes.split(","));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new PermissionsRole(permissions))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("permissions", "identite.role.permissions-invalides"));
    }

    @Test
    void doitRefuserUnePermissionNulle() {
        // Arrange
        Set<String> avecNul = new HashSet<>(Arrays.asList("patient.lire", null));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new PermissionsRole(avecNul));
    }

    @Test
    void doitRefuserDesPermissionsAbsentes() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new PermissionsRole(null));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"a", "Conseillere", "-vinafood", "conseillere vinafood"})
    void doitRefuserUnCodeDeRoleNonConforme(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeRole(code));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"j tremblay", "é"})
    void doitRefuserUnSujetNonImprimable(String sujet) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new SujetUtilisateur(sujet));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" a "})
    void doitRefuserUnNomDeRoleTropCourt(String nom) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomRole(nom));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" a "})
    void doitRefuserUnNomAfficheTropCourt(String nom) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomAffiche(nom));
    }

    @Test
    void doitRefuserUnNomDeRoleTropLong() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomRole("n".repeat(101)));
    }

    @Test
    void doitRefuserUnNomAfficheTropLong() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new NomAffiche("n".repeat(151)));
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 100})
    void doitAccepterUnNomDeRoleAuxBornes(int longueur) {
        // Act
        NomRole nom = new NomRole("n".repeat(longueur));

        // Assert
        assertThat(nom.valeur()).hasSize(longueur);
    }
}
