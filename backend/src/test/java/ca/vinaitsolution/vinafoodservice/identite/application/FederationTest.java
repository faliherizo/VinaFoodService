package ca.vinaitsolution.vinafoodservice.identite.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DefinirProtectionAdministrationCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.EmettreJetonScimCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RevoquerJetonScimCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DefinirProtectionAdministrationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.EmettreJetonScimGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RevoquerJetonScimGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.critere.CriteresScim;
import ca.vinaitsolution.vinafoodservice.identite.application.port.FederationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ProvisionnementLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireGroupeProvisionneRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireJetonScimRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireProtectionAdministrationRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireUtilisateurProvisionneRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerGroupesProvisionnesRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerRolesGroupesRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ListerUtilisateursProvisionnesRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.VerifierJetonScimRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireGroupeProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireJetonScimGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireProtectionAdministrationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireUtilisateurProvisionneGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerGroupesProvisionnesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerRolesGroupesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.ListerUtilisateursProvisionnesGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.VerifierJetonScimGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.service.ProtectionSession;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.EtatJetonScimVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeProvisionneVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeRolesVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.JetonScimEmisVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.ProtectionAdministrationVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurProvisionneVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ProtectionAdministration;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.SecondFacteurRequisPourProteger;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PreuveSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SecretScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.doublure.ProtectionAdministrationMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.ProvisionnementMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import ca.vinaitsolution.vinafoodservice.support.RegistreLocatairesFixe;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.catchThrowable;

/** Jeton SCIM, protection de l'administration et lectures de la fédération (ENF-08 à ENF-10, ADR 0111), contre les doublures. */
class FederationTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-04T12:00:00Z");
    private static final SecretScim SECRET = new SecretScim("k".repeat(43));
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final ProvisionnementMemoire memoire = new ProvisionnementMemoire();
    private final ProtectionAdministrationMemoire protections = new ProtectionAdministrationMemoire();
    private final EmettreJetonScimGestionnaire emettre = new EmettreJetonScimGestionnaire(memoire, () -> SECRET,
            new HorlogeReglable(MAINTENANT));
    private final RevoquerJetonScimGestionnaire revoquer = new RevoquerJetonScimGestionnaire(memoire);
    private final VerifierJetonScimGestionnaire verifier = new VerifierJetonScimGestionnaire(memoire,
            new RegistreLocatairesFixe(Set.of(locataire)));
    private final DefinirProtectionAdministrationGestionnaire definir = new DefinirProtectionAdministrationGestionnaire(protections);
    private final ProtectionSession session = new ProtectionSession(protections, () -> Set.of("identite.administrer", "menu.administrer"));

    private Optional<LocataireId> verifier(String porteur) {
        return verifier.traiter(new VerifierJetonScimRequete(porteur));
    }

    @Test
    void doitEmettreUnJetonPrefixeDuTenantDontSeuleLEmpreinteEstGardee() {
        // Act
        JetonScimEmisVue emis = emettre.traiter(new EmettreJetonScimCommande(locataire));

        // Assert
        assertThat(emis.jeton()).isEqualTo(locataire.valeur() + "." + SECRET.valeur());
        assertThat(emis.emisLe()).isEqualTo(MAINTENANT);
        assertThat(memoire.charger(locataire).orElseThrow().empreinte().valeur()).doesNotContain(SECRET.valeur());
        assertThat(verifier(emis.jeton())).contains(locataire);
    }

    @Test
    void doitRefuserLeJetonRevoque() {
        // Arrange
        JetonScimEmisVue emis = emettre.traiter(new EmettreJetonScimCommande(locataire));
        revoquer.traiter(new RevoquerJetonScimCommande(locataire));

        // Act
        Optional<LocataireId> verifie = verifier(emis.jeton());

        // Assert
        assertThat(verifie).isEmpty();
    }

    @Test
    void doitRefuserLeJetonDUnTenantInactif() {
        // Arrange
        LocataireId inactif = new LocataireId(UUID.randomUUID());
        JetonScimEmisVue emis = new EmettreJetonScimGestionnaire(memoire, () -> SECRET, new HorlogeReglable(MAINTENANT))
                .traiter(new EmettreJetonScimCommande(inactif));

        // Act
        Optional<LocataireId> verifie = verifier(emis.jeton());

        // Assert
        assertThat(verifie).isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"sans-separateur", "pas-un-uuid.kkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkk",
            "0f3c2b1a-0000-4000-8000-00000000D3A0.kkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkkk"})
    void doitRefuserUnPorteurMalForme(String porteur) {
        // Act
        Optional<LocataireId> verifie = verifier(porteur);

        // Assert
        assertThat(verifie).isEmpty();
    }

    @Test
    void doitRefuserUnSecretMalFormeOuFaux() {
        // Arrange
        emettre.traiter(new EmettreJetonScimCommande(locataire));

        // Act
        Optional<LocataireId> malForme = verifier(locataire.valeur() + ".court");

        // Assert
        assertThat(malForme).isEmpty();
        assertThat(verifier(locataire.valeur() + "." + "z".repeat(43))).isEmpty();
    }

    @Test
    void doitExigerLeSecondFacteurQuandLaSessionLePorte() {
        // Act
        definir.traiter(new DefinirProtectionAdministrationCommande(locataire, true, "c1", Set.of("pwd", "c1")));

        // Assert
        assertThat(protections.charger(locataire)).contains(new ProtectionAdministration(locataire, true, new PreuveSecondFacteur("c1")));
    }

    @Test
    void doitRefuserDExigerLeSecondFacteurDepuisUneSessionSansPreuve() {
        // Arrange
        DefinirProtectionAdministrationCommande commande = new DefinirProtectionAdministrationCommande(locataire, true, "mfa",
                Set.of("pwd"));

        // Act
        Throwable refus = catchThrowable(() -> definir.traiter(commande));

        // Assert
        assertThat(refus).isInstanceOf(SecondFacteurRequisPourProteger.class);
        assertThat(protections.charger(locataire)).isEmpty();
    }

    @Test
    void doitLeverLaProtectionSansPreuveEtRefuserUnePreuveInvalide() {
        // Arrange
        DefinirProtectionAdministrationCommande invalide = new DefinirProtectionAdministrationCommande(locataire, false, "deux mots",
                Set.of());
        definir.traiter(new DefinirProtectionAdministrationCommande(locataire, false, "mfa", Set.of()));

        // Act
        Throwable refus = catchThrowable(() -> definir.traiter(invalide));

        // Assert
        assertThat(refus).isInstanceOf(ValidationEchouee.class);
        assertThat(protections.charger(locataire)).contains(ProtectionAdministration.parDefaut(locataire));
    }

    @Test
    void doitRetirerLesPermissionsAdministrativesDUneSessionSansPreuve() {
        // Arrange
        protections.enregistrer(new ProtectionAdministration(locataire, true, PreuveSecondFacteur.PAR_DEFAUT));
        PermissionsEffectivesVue permissions = new PermissionsEffectivesVue(Set.of("identite.administrer", "identite.lire"),
                Map.of("menu.administrer", Set.of(UUID.randomUUID())));

        // Act
        PermissionsEffectivesVue protegees = session.proteger(locataire, permissions, Set.of("pwd"));

        // Assert
        assertThat(protegees.toutesPortees()).containsExactly("identite.lire");
        assertThat(session.proteger(locataire, permissions, Set.of("pwd", "otp"))).isEqualTo(permissions);
    }

    @Test
    void doitLaisserLesPermissionsQuandRienNEstExigeOuAdministratif() {
        // Arrange
        PermissionsEffectivesVue administrateur = new PermissionsEffectivesVue(Set.of("identite.administrer"), Map.of());
        PermissionsEffectivesVue lecteur = new PermissionsEffectivesVue(Set.of("identite.lire"), Map.of());

        // Act
        PermissionsEffectivesVue parDefaut = session.proteger(locataire, administrateur, Set.of());

        // Assert
        assertThat(parDefaut).isEqualTo(administrateur);
        protections.enregistrer(new ProtectionAdministration(locataire, true, PreuveSecondFacteur.PAR_DEFAUT));
        assertThat(session.proteger(locataire, lecteur, Set.of())).isEqualTo(lecteur);
    }

    @Test
    void doitLireLaProtectionParDefautOuDefinie() {
        // Arrange
        ProtectionAdministrationVue definie = new ProtectionAdministrationVue(true, "c1");
        LireProtectionAdministrationGestionnaire sans = new LireProtectionAdministrationGestionnaire(lecture(Optional.empty()));

        // Act
        Optional<ProtectionAdministrationVue> parDefaut = sans.traiter(new LireProtectionAdministrationRequete(locataire));

        // Assert
        assertThat(parDefaut).contains(new ProtectionAdministrationVue(false, "mfa"));
        assertThat(new LireProtectionAdministrationGestionnaire(lecture(Optional.of(definie)))
                .traiter(new LireProtectionAdministrationRequete(locataire))).contains(definie);
    }

    @Test
    void doitConfierChaqueLectureAuPortDeLecture() {
        // Arrange
        UtilisateurProvisionneVue jeanne = new UtilisateurProvisionneVue(UUID.randomUUID(), "jtremblay", "Jeanne", "oid-j", true);
        GroupeProvisionneVue groupe = new GroupeProvisionneVue(UUID.randomUUID(), "Cuisiniers", Optional.empty(), List.of());
        ProvisionnementLecture provisionnement = provisionnement(jeanne, groupe);
        CriteresScim criteres = new CriteresScim(Optional.empty(), 1, 10);

        // Act
        Optional<UtilisateurProvisionneVue> lu = new LireUtilisateurProvisionneGestionnaire(provisionnement)
                .traiter(new LireUtilisateurProvisionneRequete(locataire, new UtilisateurId(jeanne.id())));

        // Assert
        assertThat(lu).contains(jeanne);
        assertThat(new ListerUtilisateursProvisionnesGestionnaire(provisionnement)
                .traiter(new ListerUtilisateursProvisionnesRequete(locataire, criteres)).elements()).containsExactly(jeanne);
        assertThat(new LireGroupeProvisionneGestionnaire(provisionnement)
                .traiter(new LireGroupeProvisionneRequete(locataire, new GroupeProvisionneId(groupe.id())))).contains(groupe);
        assertThat(new ListerGroupesProvisionnesGestionnaire(provisionnement)
                .traiter(new ListerGroupesProvisionnesRequete(locataire, criteres)).elements()).containsExactly(groupe);
    }

    @Test
    void doitLireLEtatDuJetonEtLesRolesDesGroupes() {
        // Arrange
        FederationLecture lecture = lecture(Optional.empty());

        // Act
        Optional<EtatJetonScimVue> jeton = new LireJetonScimGestionnaire(lecture).traiter(new LireJetonScimRequete(locataire));

        // Assert
        assertThat(jeton).contains(new EtatJetonScimVue(MAINTENANT));
        assertThat(new ListerRolesGroupesGestionnaire(lecture).traiter(new ListerRolesGroupesRequete(locataire, new Pagination(1, 20)))
                .total()).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({"0,10", "1,101", "1,-1", "1000001,10"})
    void doitBornerLaTrancheSCIM(int debut, int nombre) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CriteresScim(Optional.empty(), debut, nombre));
    }

    @Test
    void doitDecalerDuPremierRang() {
        // Act
        int decalage = new CriteresScim(Optional.of(new CriteresScim.Egalite("userName", "x")), 11, 0).decalage();

        // Assert
        assertThat(decalage).isEqualTo(10);
    }

    private static FederationLecture lecture(Optional<ProtectionAdministrationVue> protection) {
        return new FederationLecture() {
            @Override
            public Optional<EtatJetonScimVue> jeton(LocataireId tenant) {
                return Optional.of(new EtatJetonScimVue(MAINTENANT));
            }

            @Override
            public Page<GroupeRolesVue> groupes(LocataireId tenant, Pagination pagination) {
                return new Page<>(List.of(new GroupeRolesVue(UUID.randomUUID(), "Cuisiniers", 2, List.of())), 1, 20, 1);
            }

            @Override
            public Optional<ProtectionAdministrationVue> protection(LocataireId tenant) {
                return protection;
            }
        };
    }

    private static ProvisionnementLecture provisionnement(UtilisateurProvisionneVue utilisateur, GroupeProvisionneVue groupe) {
        return new ProvisionnementLecture() {
            @Override
            public Optional<UtilisateurProvisionneVue> utilisateur(LocataireId tenant, UtilisateurId id) {
                return Optional.of(utilisateur).filter(vue -> vue.id().equals(id.valeur()));
            }

            @Override
            public Page<UtilisateurProvisionneVue> utilisateurs(LocataireId tenant, CriteresScim criteres) {
                return new Page<>(List.of(utilisateur), criteres.debut(), criteres.nombre(), 1);
            }

            @Override
            public Optional<GroupeProvisionneVue> groupe(LocataireId tenant, GroupeProvisionneId id) {
                return Optional.of(groupe).filter(vue -> vue.id().equals(id.valeur()));
            }

            @Override
            public Page<GroupeProvisionneVue> groupes(LocataireId tenant, CriteresScim criteres) {
                return new Page<>(List.of(groupe), criteres.debut(), criteres.nombre(), 1);
            }
        };
    }
}
