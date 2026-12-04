package ca.vinaitsolution.vinafoodservice.identite.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DefinirOrganisationUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerOrganisationUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DefinirOrganisationUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RetirerOrganisationUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireOrganisationUtilisateurRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireOrganisationUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.OrganisationUtilisateurVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.OrganisationPartenaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AccesLectureMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AppartenanceOrganisationMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.OrganisationsPartenairesFixes;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** VF-01c, CA-1 et CA-2 : rattacher un utilisateur du tenant à une organisation partenaire du tenant, l'en détacher, le lire. */
class OrganisationUtilisateurTest {

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID boreale = UUID.randomUUID();
    private final UtilisateurId inconnu = new UtilisateurId(UUID.randomUUID());
    private final IdentiteMemoire utilisateurs = new IdentiteMemoire();
    private final AppartenanceOrganisationMemoire appartenances = new AppartenanceOrganisationMemoire();
    private final OrganisationsPartenairesFixes organisations = new OrganisationsPartenairesFixes();
    private final DefinirOrganisationUtilisateurGestionnaire definition = new DefinirOrganisationUtilisateurGestionnaire(utilisateurs,
            appartenances, organisations);
    private final RetirerOrganisationUtilisateurGestionnaire retrait = new RetirerOrganisationUtilisateurGestionnaire(utilisateurs,
            appartenances);
    private final LireOrganisationUtilisateurGestionnaire lecture = new LireOrganisationUtilisateurGestionnaire(
            new AccesLectureMemoire(utilisateurs), appartenances);
    private Utilisateur cheffe;

    @BeforeEach
    void inscrire() {
        cheffe = IdentiteFabrique.utilisateur(locataire, "cheffe");
        utilisateurs.ajouter(cheffe);
        organisations.inscrire(locataire, boreale, Set.of());
    }

    @Test
    void doitRattacherLUtilisateurALOrganisation() {
        // Act
        definition.traiter(definir(cheffe.id(), boreale));

        // Assert
        assertThat(lire(cheffe.id())).contains(new OrganisationUtilisateurVue(boreale));
    }

    @Test
    void doitRendreVidePourUnUtilisateurDuDonneurDOrdre() {
        // Act
        Optional<OrganisationUtilisateurVue> organisation = lire(cheffe.id());

        // Assert
        assertThat(organisation).isEmpty();
    }

    @Test
    void doitDetacherLUtilisateur() {
        // Arrange
        definition.traiter(definir(cheffe.id(), boreale));

        // Act
        retrait.traiter(new RetirerOrganisationUtilisateurCommande(locataire, cheffe.id()));

        // Assert
        assertThat(lire(cheffe.id())).isEmpty();
    }

    @Test
    void doitRefuserUneOrganisationDUnAutreTenant() {
        // Arrange
        UUID organisationVoisine = UUID.randomUUID();
        organisations.inscrire(new LocataireId(UUID.randomUUID()), organisationVoisine, Set.of());

        // Act & Assert
        assertThatExceptionOfType(OrganisationPartenaireIntrouvable.class)
                .isThrownBy(() -> definition.traiter(definir(cheffe.id(), organisationVoisine)));
    }

    @Test
    void doitRefuserDeRattacherUnUtilisateurInconnu() {
        // Act & Assert
        assertThatExceptionOfType(UtilisateurIntrouvable.class).isThrownBy(() -> definition.traiter(definir(inconnu, boreale)));
    }

    @Test
    void doitRefuserDeDetacherUnUtilisateurInconnu() {
        // Act & Assert
        assertThatExceptionOfType(UtilisateurIntrouvable.class)
                .isThrownBy(() -> retrait.traiter(new RetirerOrganisationUtilisateurCommande(locataire, inconnu)));
    }

    @Test
    void doitRefuserDeLireLOrganisationDUnUtilisateurInconnu() {
        // Act & Assert
        assertThatExceptionOfType(UtilisateurIntrouvable.class).isThrownBy(() -> lire(inconnu));
    }

    @Test
    void doitExigerUneOrganisation() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new OrganisationPartenaireId(null));
    }

    private DefinirOrganisationUtilisateurCommande definir(UtilisateurId utilisateur, UUID organisation) {
        return new DefinirOrganisationUtilisateurCommande(locataire, utilisateur, new OrganisationPartenaireId(organisation));
    }

    private Optional<OrganisationUtilisateurVue> lire(UtilisateurId utilisateur) {
        return lecture.traiter(new LireOrganisationUtilisateurRequete(locataire, utilisateur));
    }
}
