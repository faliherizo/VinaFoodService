package ca.vinaitsolution.vinafoodservice.identite.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DefinirOrganisationUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerOrganisationUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.DefinirOrganisationUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.RetirerOrganisationUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.LireOrganisationUtilisateurRequete;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire.LireOrganisationUtilisateurGestionnaire;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.AppartenanceVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.OrganisationUtilisateurVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.OrganisationPartenaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CibleAppartenance;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AccesLectureMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.AppartenanceOrganisationMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteMemoire;
import ca.vinaitsolution.vinafoodservice.identite.doublure.OrganisationsPartenairesFixes;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * VF-01c, VF-85 (ADR 0201) : rattacher un utilisateur du tenant au donneur d'ordre ou à une organisation partenaire du tenant, à partir
 * du jour de l'horloge ; mettre fin au rattachement ; lire le rattachement en vigueur et l'historique daté.
 */
class OrganisationUtilisateurTest {

    private static final LocalDate JANVIER = LocalDate.of(2026, 1, 5);

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final UUID boreale = UUID.randomUUID();
    private final UtilisateurId inconnu = new UtilisateurId(UUID.randomUUID());
    private final IdentiteMemoire utilisateurs = new IdentiteMemoire();
    private final AppartenanceOrganisationMemoire appartenances = new AppartenanceOrganisationMemoire();
    private final OrganisationsPartenairesFixes organisations = new OrganisationsPartenairesFixes();
    private final HorlogeReglable horloge = new HorlogeReglable(JANVIER.atStartOfDay(ZoneOffset.UTC).toInstant());
    private final GenerateurIdentifiant identifiants = UUID::randomUUID;
    private final DefinirOrganisationUtilisateurGestionnaire definition = new DefinirOrganisationUtilisateurGestionnaire(utilisateurs,
            appartenances, organisations, new DefinirOrganisationUtilisateurGestionnaire.Services(identifiants, horloge));
    private final RetirerOrganisationUtilisateurGestionnaire retrait = new RetirerOrganisationUtilisateurGestionnaire(utilisateurs,
            appartenances, horloge);
    private final LireOrganisationUtilisateurGestionnaire lecture = new LireOrganisationUtilisateurGestionnaire(
            new AccesLectureMemoire(utilisateurs), appartenances, horloge);
    private Utilisateur cheffe;

    @BeforeEach
    void inscrire() {
        cheffe = IdentiteFabrique.utilisateur(locataire, "cheffe");
        utilisateurs.ajouter(cheffe);
        organisations.inscrire(locataire, boreale, Set.of());
    }

    @Test
    void doitRattacherLUtilisateurALOrganisationDesLeJourDeLHorloge() {
        // Act
        definition.traiter(definir(cheffe.id(), partenaire(boreale)));

        // Assert
        assertThat(lire(cheffe.id()).enVigueur()).contains(new AppartenanceVue(false, Optional.of(boreale), JANVIER, Optional.empty()));
    }

    @Test
    void doitRattacherLUtilisateurAuDonneurDOrdreExplicitement() {
        // Act
        definition.traiter(definir(cheffe.id(), new CibleAppartenance.DonneurDOrdre()));

        // Assert
        assertThat(lire(cheffe.id()).enVigueur()).contains(new AppartenanceVue(true, Optional.empty(), JANVIER, Optional.empty()));
    }

    @Test
    void doitRendreAucunRattachementPourUnUtilisateurQuiNEnAAucun() {
        // Act
        OrganisationUtilisateurVue organisation = lire(cheffe.id());

        // Assert
        assertThat(organisation).isEqualTo(new OrganisationUtilisateurVue(Optional.empty(), List.of()));
    }

    @Test
    void doitTerminerLaPeriodeEtEnOuvrirUneNouvelleAuChangementDOrganisation() {
        // Arrange
        definition.traiter(definir(cheffe.id(), partenaire(boreale)));
        horloge.avancer(Duration.ofDays(10));

        // Act
        definition.traiter(definir(cheffe.id(), new CibleAppartenance.DonneurDOrdre()));

        // Assert
        assertThat(lire(cheffe.id()).historique()).containsExactly(
                new AppartenanceVue(true, Optional.empty(), JANVIER.plusDays(10), Optional.empty()),
                new AppartenanceVue(false, Optional.of(boreale), JANVIER, Optional.of(JANVIER.plusDays(10))));
    }

    @Test
    void doitCorrigerLaPeriodeOuverteLeJourMeme() {
        // Arrange
        definition.traiter(definir(cheffe.id(), partenaire(boreale)));

        // Act
        definition.traiter(definir(cheffe.id(), new CibleAppartenance.DonneurDOrdre()));

        // Assert
        assertThat(lire(cheffe.id()).historique()).containsExactly(new AppartenanceVue(true, Optional.empty(), JANVIER, Optional.empty()));
    }

    @Test
    void doitNeRienChangerPourLaMemeOrganisation() {
        // Arrange
        definition.traiter(definir(cheffe.id(), partenaire(boreale)));
        horloge.avancer(Duration.ofDays(10));

        // Act
        definition.traiter(definir(cheffe.id(), partenaire(boreale)));

        // Assert
        assertThat(lire(cheffe.id()).historique()).hasSize(1);
    }

    @Test
    void doitMettreFinAuRattachementLeJourDeLHorloge() {
        // Arrange
        definition.traiter(definir(cheffe.id(), partenaire(boreale)));
        horloge.avancer(Duration.ofDays(10));

        // Act
        retrait.traiter(new RetirerOrganisationUtilisateurCommande(locataire, cheffe.id()));

        // Assert
        assertThat(lire(cheffe.id())).isEqualTo(new OrganisationUtilisateurVue(Optional.empty(),
                List.of(new AppartenanceVue(false, Optional.of(boreale), JANVIER, Optional.of(JANVIER.plusDays(10))))));
    }

    @Test
    void doitRetirerLeRattachementOuvertLeJourMeme() {
        // Arrange
        definition.traiter(definir(cheffe.id(), partenaire(boreale)));

        // Act
        retrait.traiter(new RetirerOrganisationUtilisateurCommande(locataire, cheffe.id()));

        // Assert
        assertThat(lire(cheffe.id()).historique()).isEmpty();
    }

    @Test
    void doitTolererLaFinDUnRattachementInexistant() {
        // Act
        retrait.traiter(new RetirerOrganisationUtilisateurCommande(locataire, cheffe.id()));

        // Assert
        assertThat(lire(cheffe.id()).historique()).isEmpty();
    }

    @Test
    void doitRefuserUneOrganisationDUnAutreTenant() {
        // Arrange
        UUID organisationVoisine = UUID.randomUUID();
        organisations.inscrire(new LocataireId(UUID.randomUUID()), organisationVoisine, Set.of());

        // Act & Assert
        assertThatExceptionOfType(OrganisationPartenaireIntrouvable.class)
                .isThrownBy(() -> definition.traiter(definir(cheffe.id(), partenaire(organisationVoisine))));
    }

    @Test
    void doitRefuserDeRattacherUnUtilisateurInconnu() {
        // Act & Assert
        assertThatExceptionOfType(UtilisateurIntrouvable.class)
                .isThrownBy(() -> definition.traiter(definir(inconnu, new CibleAppartenance.DonneurDOrdre())));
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

    private static CibleAppartenance partenaire(UUID organisation) {
        return new CibleAppartenance.Partenaire(new OrganisationPartenaireId(organisation));
    }

    private DefinirOrganisationUtilisateurCommande definir(UtilisateurId utilisateur, CibleAppartenance cible) {
        return new DefinirOrganisationUtilisateurCommande(locataire, utilisateur, cible);
    }

    private OrganisationUtilisateurVue lire(UtilisateurId utilisateur) {
        return lecture.traiter(new LireOrganisationUtilisateurRequete(locataire, utilisateur));
    }
}
