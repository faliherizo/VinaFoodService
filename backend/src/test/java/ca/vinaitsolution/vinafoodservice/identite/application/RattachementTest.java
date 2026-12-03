package ca.vinaitsolution.vinafoodservice.identite.application;

import ca.vinaitsolution.vinafoodservice.identite.application.port.GenerateurInvitation;
import ca.vinaitsolution.vinafoodservice.commun.application.port.FournisseursIdentite;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.FournisseurIdentiteVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.AccepterInvitationCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DetacherIdentiteCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.InviterUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RattacherIdentiteCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.AccepterInvitationGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DetacherIdentiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.InviterUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RattacherIdentiteGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.InvitationEmiseVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.IdentiteExterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.InvitationRattachement;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.FournisseurNonConfigure;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.IdentiteExterneIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.InvitationInvalide;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.InvitationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeInvitation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentiteExterneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.ReferenceExterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.RattachementMemoire;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Gestionnaires du rattachement contre les doublures (MT-12 a, CA-4, CA-8). */
class RattachementTest {

    private static final Instant MAINTENANT = Instant.parse("2026-11-25T12:00:00Z");
    private static final String EMETTEUR = "https://idp.exemple.ca/a";
    private static final CodeInvitation CODE = new CodeInvitation("B".repeat(43));
    /** Toujours le même code ; empreinte réduite au code lui-même, préfixé. */
    private static final GenerateurInvitation CODES = new GenerateurInvitation() {
        @Override
        public CodeInvitation nouveau() {
            return CODE;
        }

        @Override
        public String empreinte(CodeInvitation code) {
            return "empreinte-" + code.reveler();
        }
    };
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final IdentiteMemoire comptes = new IdentiteMemoire();
    private final RattachementMemoire memoire = new RattachementMemoire();
    private final Map<LocataireId, FournisseurIdentiteVue> fournisseurs = new HashMap<>();
    private final FournisseursIdentite publies = new FournisseursIdentite() {
        @Override
        public Optional<FournisseurIdentiteVue> actifParEmetteur(String emetteur) {
            return Optional.empty();
        }

        @Override
        public Optional<FournisseurIdentiteVue> actifDuLocataire(LocataireId tenant) {
            return Optional.ofNullable(fournisseurs.get(tenant));
        }
    };
    private final RattacherIdentiteGestionnaire rattachement = new RattacherIdentiteGestionnaire(comptes, memoire, publies, UUID::randomUUID);
    private final DetacherIdentiteGestionnaire detachement = new DetacherIdentiteGestionnaire(memoire);
    private final InviterUtilisateurGestionnaire invitation = new InviterUtilisateurGestionnaire(comptes, memoire, CODES,
            horloge(MAINTENANT));
    private final AccepterInvitationGestionnaire acceptation = acceptation(MAINTENANT);
    private final Utilisateur compte = IdentiteFabrique.utilisateur(locataire, "jtremblay");

    private AccepterInvitationGestionnaire acceptation(Instant instant) {
        return new AccepterInvitationGestionnaire(memoire, memoire, CODES, new AccepterInvitationGestionnaire.Services(UUID::randomUUID,
                horloge(instant)));
    }

    private static Horloge horloge(Instant instant) {
        return new Horloge() {
            @Override
            public Instant maintenant() {
                return instant;
            }

            @Override
            public LocalDate aujourdhui() {
                return LocalDate.ofInstant(instant, ZoneOffset.UTC);
            }
        };
    }

    @BeforeEach
    void preparer() {
        comptes.ajouter(compte);
        fournisseurs.put(locataire, new FournisseurIdentiteVue(locataire, EMETTEUR, "client", "api", EMETTEUR + "/cles", "oid", "e"));
    }

    private AccepterInvitationCommande accepter(String sujet) {
        return new AccepterInvitationCommande(locataire, new ReferenceExterne(EMETTEUR, sujet), CODE);
    }

    @Test
    void doitRattacherChezLeFournisseurDuTenant() {
        // Act
        IdentiteExterneId id = rattachement.traiter(new RattacherIdentiteCommande(locataire, compte.id(), "abc"));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(IdentiteExterne::reference)
                .isEqualTo(new ReferenceExterne(EMETTEUR, "abc"));
    }

    @Test
    void doitRefuserDeRattacherSansFournisseurActif() {
        // Arrange
        fournisseurs.clear();
        RattacherIdentiteCommande commande = new RattacherIdentiteCommande(locataire, compte.id(), "abc");

        // Act & Assert
        assertThatExceptionOfType(FournisseurNonConfigure.class).isThrownBy(() -> rattachement.traiter(commande));
    }

    @Test
    void doitRefuserDeRattacherUnCompteInconnu() {
        // Arrange
        RattacherIdentiteCommande commande = new RattacherIdentiteCommande(locataire, new UtilisateurId(UUID.randomUUID()), "abc");

        // Act & Assert
        assertThatExceptionOfType(UtilisateurIntrouvable.class).isThrownBy(() -> rattachement.traiter(commande));
    }

    @Test
    void doitDetacherUneIdentiteDuCompte() {
        // Arrange
        IdentiteExterneId id = rattachement.traiter(new RattacherIdentiteCommande(locataire, compte.id(), "abc"));

        // Act
        detachement.traiter(new DetacherIdentiteCommande(locataire, compte.id(), id));

        // Assert
        assertThat(memoire.charger(locataire, id)).isEmpty();
    }

    @Test
    void doitRefuserDeDetacherLIdentiteDUnAutreCompte() {
        // Arrange
        IdentiteExterneId id = rattachement.traiter(new RattacherIdentiteCommande(locataire, compte.id(), "abc"));
        DetacherIdentiteCommande commande = new DetacherIdentiteCommande(locataire, new UtilisateurId(UUID.randomUUID()), id);

        // Act & Assert
        assertThatExceptionOfType(IdentiteExterneIntrouvable.class).isThrownBy(() -> detachement.traiter(commande));
    }

    @Test
    void doitRattacherLaPersonneInvitee() {
        // Arrange
        invitation.traiter(new InviterUtilisateurCommande(locataire, compte.id()));

        // Act
        IdentiteExterneId id = acceptation.traiter(accepter("abc"));

        // Assert
        assertThat(memoire.charger(locataire, id)).get().extracting(IdentiteExterne::utilisateur).isEqualTo(compte.id());
    }

    @Test
    void doitRefuserUneInvitationDejaUtilisee() {
        // Arrange
        invitation.traiter(new InviterUtilisateurCommande(locataire, compte.id()));
        acceptation.traiter(accepter("abc"));
        AccepterInvitationCommande seconde = accepter("def");

        // Act & Assert
        assertThatExceptionOfType(InvitationInvalide.class).isThrownBy(() -> acceptation.traiter(seconde));
    }

    @Test
    void doitRefuserUneInvitationExpiree() {
        // Arrange
        invitation.traiter(new InviterUtilisateurCommande(locataire, compte.id()));
        AccepterInvitationGestionnaire tardive = acceptation(MAINTENANT.plus(Duration.ofHours(72)));
        AccepterInvitationCommande commande = accepter("abc");

        // Act & Assert
        assertThatExceptionOfType(InvitationInvalide.class).isThrownBy(() -> tardive.traiter(commande));
    }

    @Test
    void doitRefuserUneInvitationConsommeeEntreTemps() {
        // Arrange
        InvitationRattachement emise = InvitationRattachement.emettre(compte, CODES.empreinte(CODE), MAINTENANT);
        InvitationRepository concurrente = new InvitationConsommee(emise);
        AccepterInvitationGestionnaire gestionnaire = new AccepterInvitationGestionnaire(concurrente, memoire, CODES,
                new AccepterInvitationGestionnaire.Services(UUID::randomUUID, horloge(MAINTENANT)));
        AccepterInvitationCommande commande = accepter("abc");

        // Act & Assert
        assertThatExceptionOfType(InvitationInvalide.class).isThrownBy(() -> gestionnaire.traiter(commande));
    }

    @Test
    void doitTaireLeCodeDeLInvitationEmise() {
        // Act
        InvitationEmiseVue emise = invitation.traiter(new InviterUtilisateurCommande(locataire, compte.id()));

        // Assert
        assertThat(emise.code()).isEqualTo(CODE.reveler());
        assertThat(emise).hasToString("InvitationEmiseVue[***]");
    }

    @Test
    void doitRefuserDInviterUnCompteInconnu() {
        // Arrange
        InviterUtilisateurCommande commande = new InviterUtilisateurCommande(locataire, new UtilisateurId(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(UtilisateurIntrouvable.class).isThrownBy(() -> invitation.traiter(commande));
    }

    /** Invitation lue, mais consommée par une autre requête avant la sienne. */
    record InvitationConsommee(InvitationRattachement emise) implements InvitationRepository {

        @Override
        public void ajouter(InvitationRattachement invitation) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<InvitationRattachement> parEmpreinte(LocataireId locataire, String empreinte) {
            return Optional.of(emise);
        }

        @Override
        public boolean consommer(InvitationRattachement invitation) {
            return false;
        }
    }
}
