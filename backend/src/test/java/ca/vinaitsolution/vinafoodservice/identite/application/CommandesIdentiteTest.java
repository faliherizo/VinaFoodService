package ca.vinaitsolution.vinafoodservice.identite.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.AttribuerRoleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.CreerRoleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DesactiverUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.InscrireUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ReactiverUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerAttributionCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.AttribuerRoleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ChangerEtatUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.CreerRoleGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.InscrireUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RetirerAttributionGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.validator.AttribuerRoleValidator;
import ca.vinaitsolution.vinafoodservice.identite.application.validator.CreerRoleValidator;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Role;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AttributionIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AutoAttributionInterdite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.PlafondLicencesAtteint;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AttributionId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteMemoire;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Gestionnaires de l'administration des accès (MT-07) contre la doublure en mémoire. */
class CommandesIdentiteTest {

    private static final String INITIAL = "administrateur-initial";
    private static final Acteur DEMANDEUR = new Acteur("administratrice");
    private static final UUID HULL = UUID.randomUUID();
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final IdentiteMemoire memoire = new IdentiteMemoire();
    private final CreerRoleGestionnaire creationRole = new CreerRoleGestionnaire(
            new CreerRoleValidator(() -> Set.of("patient.lire", "organisation.lire")), memoire, UUID::randomUUID);
    private final RegistreLocataires registre = new RegistreLocataires() {
        @Override
        public boolean estActif(LocataireId tenant) {
            return true;
        }

        @Override
        public boolean estAdministrateurInitial(LocataireId tenant, String sujet) {
            return INITIAL.equals(sujet);
        }
    };
    private Optional<Integer> plafond = Optional.empty();
    private final InscrireUtilisateurGestionnaire inscription = new InscrireUtilisateurGestionnaire(memoire, UUID::randomUUID,
            tenant -> plafond);
    private final ChangerEtatUtilisateurGestionnaire etat = new ChangerEtatUtilisateurGestionnaire(memoire, tenant -> plafond);
    private final AttribuerRoleGestionnaire attribution = new AttribuerRoleGestionnaire(
            new AttribuerRoleValidator(memoire, memoire, (tenant, installation) -> installation.equals(HULL.toString()), registre),
            memoire, UUID::randomUUID);
    private final RetirerAttributionGestionnaire retrait = new RetirerAttributionGestionnaire(memoire);

    @Test
    void doitCreerUnRoleAuxPermissionsConnues() {
        // Act
        RoleId id = creationRole.traiter(new CreerRoleCommande(locataire, "pharmacienne-atb", "Pharmacienne ATB",
                Set.of("patient.lire")));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(role -> role.permissions().codes())
                .isEqualTo(Set.of("patient.lire"));
    }

    @Test
    void doitRefuserUnePermissionInconnueDuLogiciel() {
        // Arrange
        CreerRoleCommande commande = new CreerRoleCommande(locataire, "pharmacienne-atb", "Pharmacienne ATB",
                Set.of("patient.lire", "patient.tout"));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creationRole.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("permissions", "identite.role.permission-inconnue"));
    }

    @Test
    void doitRapporterTousLesChampsInvalidesDuRoleEnUnePasse() {
        // Arrange
        CreerRoleCommande commande = new CreerRoleCommande(locataire, "X", "", Set.of());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> creationRole.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().extracting(erreur -> ((ErreurChamp) erreur).champ())
                .containsExactly("code", "nom", "permissions");
    }

    @Test
    void doitInscrireUnUtilisateurActif() {
        // Act
        UtilisateurId id = inscription.traiter(new InscrireUtilisateurCommande(locataire, "jtremblay", "Jeanne Tremblay"));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(Utilisateur::estActif).isEqualTo(true);
    }

    @Test
    void doitRapporterLeSujetEtLeNomInvalidesEnUnePasse() {
        // Arrange
        InscrireUtilisateurCommande commande = new InscrireUtilisateurCommande(locataire, " ", "J");

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> inscription.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList().extracting(erreur -> ((ErreurChamp) erreur).champ())
                .containsExactly("sujet", "nomAffiche");
    }

    @Test
    void doitInscrireSousLePlafondDeLicences() {
        // Arrange
        plafond = Optional.of(2);
        utilisateur();

        // Act
        UtilisateurId id = inscription.traiter(new InscrireUtilisateurCommande(locataire, "mgagnon", "Marie Gagnon"));

        // Assert
        assertThat(memoire.charger(locataire, id)).isPresent();
    }

    @Test
    void doitRefuserLInscriptionAuPlafondDeLicences() {
        // Arrange
        plafond = Optional.of(1);
        utilisateur();
        InscrireUtilisateurCommande commande = new InscrireUtilisateurCommande(locataire, "mgagnon", "Marie Gagnon");

        // Act & Assert
        assertThatExceptionOfType(PlafondLicencesAtteint.class).isThrownBy(() -> inscription.traiter(commande));
    }

    @Test
    void doitRefuserLaReactivationAuPlafondDeLicences() {
        // Arrange
        Utilisateur desactive = utilisateur();
        etat.traiter(new DesactiverUtilisateurCommande(locataire, desactive.id()));
        inscription.traiter(new InscrireUtilisateurCommande(locataire, "mgagnon", "Marie Gagnon"));
        plafond = Optional.of(1);
        ReactiverUtilisateurCommande commande = new ReactiverUtilisateurCommande(locataire, desactive.id());

        // Act & Assert
        assertThatExceptionOfType(PlafondLicencesAtteint.class).isThrownBy(() -> etat.traiter(commande));
    }

    @Test
    void doitDesactiverPuisReactiverUnUtilisateur() {
        // Arrange
        Utilisateur utilisateur = utilisateur();
        etat.traiter(new DesactiverUtilisateurCommande(locataire, utilisateur.id()));

        // Act
        etat.traiter(new ReactiverUtilisateurCommande(locataire, utilisateur.id()));

        // Assert
        assertThat(memoire.charger(locataire, utilisateur.id())).get().extracting(Utilisateur::estActif).isEqualTo(true);
    }

    @Test
    void doitRefuserDeDesactiverUnUtilisateurInconnu() {
        // Arrange
        DesactiverUtilisateurCommande commande = new DesactiverUtilisateurCommande(locataire,
                new UtilisateurId(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(UtilisateurIntrouvable.class).isThrownBy(() -> etat.traiter(commande));
    }

    @Test
    void doitRefuserDeReactiverUnUtilisateurInconnu() {
        // Arrange
        ReactiverUtilisateurCommande commande = new ReactiverUtilisateurCommande(locataire,
                new UtilisateurId(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(UtilisateurIntrouvable.class).isThrownBy(() -> etat.traiter(commande));
    }

    @Test
    void doitAttribuerUnRolePourUneInstallationActive() {
        // Arrange
        Utilisateur utilisateur = utilisateur();
        Role role = role();

        // Act
        AttributionId id = attribution.traiter(new AttribuerRoleCommande(locataire, DEMANDEUR, utilisateur.id(), role.id(),
                Optional.of(HULL)));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(trouvee -> trouvee.portee().installation())
                .isEqualTo(Optional.of(HULL));
    }

    @Test
    void doitRefuserDeSAttribuerUnRole() {
        // Arrange
        Utilisateur utilisateur = utilisateur();
        AttribuerRoleCommande commande = new AttribuerRoleCommande(locataire, new Acteur(utilisateur.identite().sujet().valeur()),
                utilisateur.id(), role().id(), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(AutoAttributionInterdite.class).isThrownBy(() -> attribution.traiter(commande));
    }

    @Test
    void doitPermettreALAdministrateurInitialSeulDeSAttribuerUnRole() {
        // Arrange
        Utilisateur initial = IdentiteFabrique.utilisateur(locataire, INITIAL);
        memoire.ajouter(initial);

        // Act
        AttributionId id = attribution.traiter(new AttribuerRoleCommande(locataire, new Acteur(INITIAL), initial.id(), role().id(),
                Optional.empty()));

        // Assert
        assertThat(memoire.charger(locataire, id)).isPresent();
    }

    @Test
    void doitRefuserALAdministrateurInitialDeSAttribuerUnRoleQuandIlNEstPlusSeul() {
        // Arrange
        Utilisateur initial = IdentiteFabrique.utilisateur(locataire, INITIAL);
        memoire.ajouter(initial);
        utilisateur();
        AttribuerRoleCommande commande = new AttribuerRoleCommande(locataire, new Acteur(INITIAL), initial.id(), role().id(),
                Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(AutoAttributionInterdite.class).isThrownBy(() -> attribution.traiter(commande));
    }

    @Test
    void doitRefuserUneInstallationInconnueOuFermee() {
        // Arrange
        AttribuerRoleCommande commande = new AttribuerRoleCommande(locataire, DEMANDEUR, utilisateur().id(), role().id(),
                Optional.of(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> attribution.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("installationId", "identite.attribution.installation-inconnue"));
    }

    @Test
    void doitRefuserUnRoleInconnu() {
        // Arrange
        AttribuerRoleCommande commande = new AttribuerRoleCommande(locataire, DEMANDEUR, utilisateur().id(),
                new RoleId(UUID.randomUUID()), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> attribution.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asList()
                .containsExactly(new ErreurChamp("roleId", "identite.attribution.role-inconnu"));
    }

    @Test
    void doitRefuserUnUtilisateurInconnuPourLAttribution() {
        // Arrange
        AttribuerRoleCommande commande = new AttribuerRoleCommande(locataire, DEMANDEUR, new UtilisateurId(UUID.randomUUID()),
                role().id(), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(UtilisateurIntrouvable.class).isThrownBy(() -> attribution.traiter(commande));
    }

    @Test
    void doitRetirerUneAttributionDeLUtilisateur() {
        // Arrange
        Utilisateur utilisateur = utilisateur();
        AttributionId id = attribution.traiter(new AttribuerRoleCommande(locataire, DEMANDEUR, utilisateur.id(), role().id(),
                Optional.empty()));

        // Act
        retrait.traiter(new RetirerAttributionCommande(locataire, utilisateur.id(), id));

        // Assert
        assertThat(memoire.charger(locataire, id)).isEmpty();
    }

    @Test
    void doitRefuserDeRetirerLAttributionDUnAutreUtilisateur() {
        // Arrange
        AttributionId id = attribution.traiter(new AttribuerRoleCommande(locataire, DEMANDEUR, utilisateur().id(), role().id(),
                Optional.empty()));
        RetirerAttributionCommande commande = new RetirerAttributionCommande(locataire,
                new UtilisateurId(UUID.randomUUID()), id);

        // Act & Assert
        assertThatExceptionOfType(AttributionIntrouvable.class).isThrownBy(() -> retrait.traiter(commande));
    }

    @Test
    void doitRendreAucunePermissionPourUneVueVide() {
        // Act
        PermissionsEffectivesVue aucune = PermissionsEffectivesVue.aucune();

        // Assert
        assertThat(aucune.toutesPortees()).isEmpty();
        assertThat(aucune.installationsAutorisees("patient.lire")).contains(Set.of());
    }

    private Utilisateur utilisateur() {
        Utilisateur utilisateur = IdentiteFabrique.utilisateur(locataire, "jtremblay-" + UUID.randomUUID());
        memoire.ajouter(utilisateur);
        return utilisateur;
    }

    private Role role() {
        Role role = IdentiteFabrique.role(locataire, "r" + UUID.randomUUID().toString().substring(0, 8), "patient.lire");
        memoire.ajouter(role);
        return role;
    }
}
