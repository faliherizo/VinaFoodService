package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ChangementAppartenance;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AppartenanceOrganisationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.AppartenanceVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.AppartenanceOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AppartenanceModifieeEntreTemps;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AppartenanceOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.SuccessionAppartenances;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AppartenanceId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CibleAppartenance;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PeriodeAppartenance;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

/** Contrat de l'historique des appartenances (ADR 0201), exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface AppartenanceOrganisationContrat {

    LocalDate JANVIER = LocalDate.of(2026, 1, 5);
    LocalDate JUILLET = LocalDate.of(2026, 7, 1);

    AppartenanceOrganisationRepository repository();

    AppartenanceOrganisationLecture lecture();

    /** Un utilisateur inscrit dans le tenant, sous ce sujet. */
    Utilisateur compte(LocataireId locataire, String sujet);

    @Test
    default void doitOuvrirUnePeriodeEnCoursEtLaRendreAuSujetDesSonPremierJour() {
        // Arrange
        Utilisateur cheffe = compte(new LocataireId(UUID.randomUUID()), "cheffe");
        CibleAppartenance boreale = partenaire();

        // Act
        repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Ouverture(periode(cheffe, boreale, JANVIER)));

        // Assert
        assertThat(repository().enCours(cheffe.locataire(), cheffe.id())).get().extracting(AppartenanceOrganisation::cible).isEqualTo(boreale);
        assertThat(lecture().cibleDuSujet(cheffe.locataire(), "cheffe", JANVIER)).contains(boreale);
        assertThat(lecture().cibleDuSujet(cheffe.locataire(), "cheffe", JANVIER.minusDays(1))).isEmpty();
    }

    @Test
    default void doitGarderLeDonneurDOrdreCommeCiblePositive() {
        // Arrange
        Utilisateur gestionnaire = compte(new LocataireId(UUID.randomUUID()), "gestionnaire");

        // Act
        repository().appliquer(gestionnaire.locataire(), new ChangementAppartenance.Ouverture(periode(gestionnaire, new CibleAppartenance.DonneurDOrdre(),
                JANVIER)));

        // Assert
        assertThat(lecture().cibleDuSujet(gestionnaire.locataire(), "gestionnaire", JUILLET)).contains(new CibleAppartenance.DonneurDOrdre());
        assertThat(lecture().historique(gestionnaire.locataire(), gestionnaire.id()))
                .containsExactly(new AppartenanceVue(true, Optional.empty(), JANVIER, Optional.empty()));
    }

    @Test
    default void doitTerminerLaPeriodeEtOuvrirLaSuivanteLeMemeJour() {
        // Arrange
        Utilisateur cheffe = compte(new LocataireId(UUID.randomUUID()), "cheffe");
        CibleAppartenance avant = partenaire();
        CibleAppartenance apres = partenaire();
        AppartenanceOrganisation premiere = periode(cheffe, avant, JANVIER);
        repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Ouverture(premiere));

        // Act
        repository().appliquer(cheffe.locataire(), SuccessionAppartenances.rattacher(repository().enCours(cheffe.locataire(), cheffe.id()),
                periode(cheffe, apres, JUILLET)));

        // Assert
        assertThat(lecture().cibleDuSujet(cheffe.locataire(), "cheffe", JUILLET.minusDays(1))).contains(avant);
        assertThat(lecture().cibleDuSujet(cheffe.locataire(), "cheffe", JUILLET)).contains(apres);
        assertThat(lecture().historique(cheffe.locataire(), cheffe.id())).extracting(AppartenanceVue::debut, AppartenanceVue::fin)
                .containsExactly(tuple(JUILLET, Optional.empty()), tuple(JANVIER, Optional.of(JUILLET)));
    }

    @Test
    default void doitCorrigerLaCibleDeLaPeriodeEnCours() {
        // Arrange
        Utilisateur cheffe = compte(new LocataireId(UUID.randomUUID()), "cheffe");
        AppartenanceOrganisation ouverte = periode(cheffe, partenaire(), JUILLET);
        repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Ouverture(ouverte));

        // Act
        repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Correction(ouverte.corrigee(new CibleAppartenance.DonneurDOrdre())));

        // Assert
        assertThat(lecture().cibleDuSujet(cheffe.locataire(), "cheffe", JUILLET)).contains(new CibleAppartenance.DonneurDOrdre());
        assertThat(lecture().historique(cheffe.locataire(), cheffe.id())).hasSize(1);
    }

    @Test
    default void doitTerminerLaPeriodeSansSuite() {
        // Arrange
        Utilisateur cheffe = compte(new LocataireId(UUID.randomUUID()), "cheffe");
        AppartenanceOrganisation ouverte = periode(cheffe, partenaire(), JANVIER);
        repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Ouverture(ouverte));

        // Act
        repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Terminaison(ouverte.termineeLe(JUILLET)));

        // Assert
        assertThat(repository().enCours(cheffe.locataire(), cheffe.id())).isEmpty();
        assertThat(lecture().cibleDuSujet(cheffe.locataire(), "cheffe", JUILLET)).isEmpty();
        assertThat(lecture().cibleDuSujet(cheffe.locataire(), "cheffe", JUILLET.minusDays(1))).isPresent();
    }

    @Test
    default void doitRetirerLaPeriodeEnCours() {
        // Arrange
        Utilisateur cheffe = compte(new LocataireId(UUID.randomUUID()), "cheffe");
        AppartenanceOrganisation ouverte = periode(cheffe, partenaire(), JUILLET);
        repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Ouverture(ouverte));

        // Act
        repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Retrait(ouverte));

        // Assert
        assertThat(lecture().historique(cheffe.locataire(), cheffe.id())).isEmpty();
    }

    @Test
    default void doitNeRienEcrireSansChangement() {
        // Arrange
        Utilisateur cheffe = compte(new LocataireId(UUID.randomUUID()), "cheffe");

        // Act
        repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Aucun());

        // Assert
        assertThat(lecture().historique(cheffe.locataire(), cheffe.id())).isEmpty();
    }

    @Test
    default void doitRefuserUneSecondePeriodeEnCours() {
        // Arrange
        Utilisateur cheffe = compte(new LocataireId(UUID.randomUUID()), "cheffe");
        repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Ouverture(periode(cheffe, partenaire(), JANVIER)));
        AppartenanceOrganisation concurrente = periode(cheffe, new CibleAppartenance.DonneurDOrdre(), JANVIER);

        // Act & Assert
        assertThatThrownBy(() -> repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Ouverture(concurrente)))
                .isInstanceOf(AppartenanceModifieeEntreTemps.class);
    }

    @Test
    default void doitRefuserDeTerminerUnePeriodeQuiNEstPlusEnCours() {
        // Arrange
        Utilisateur cheffe = compte(new LocataireId(UUID.randomUUID()), "cheffe");
        AppartenanceOrganisation ouverte = periode(cheffe, partenaire(), JANVIER);
        repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Ouverture(ouverte));
        repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Terminaison(ouverte.termineeLe(JUILLET)));
        ChangementAppartenance perime = new ChangementAppartenance.Succession(ouverte.termineeLe(JUILLET.plusDays(1)), periode(cheffe, partenaire(), JUILLET.plusDays(1)));

        // Act & Assert
        assertThatThrownBy(() -> repository().appliquer(cheffe.locataire(), perime)).isInstanceOf(AppartenanceModifieeEntreTemps.class);
    }

    @Test
    default void doitRefuserDeCorrigerUnePeriodeQuiNEstPlusEnCours() {
        // Arrange
        Utilisateur cheffe = compte(new LocataireId(UUID.randomUUID()), "cheffe");
        AppartenanceOrganisation ouverte = periode(cheffe, partenaire(), JANVIER);
        repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Ouverture(ouverte));
        repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Terminaison(ouverte.termineeLe(JUILLET)));

        // Act & Assert
        assertThatThrownBy(() -> repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Correction(ouverte)))
                .isInstanceOf(AppartenanceModifieeEntreTemps.class);
    }

    @Test
    default void doitRefuserDeRetirerUnePeriodeQuiNEstPlusEnCours() {
        // Arrange
        Utilisateur cheffe = compte(new LocataireId(UUID.randomUUID()), "cheffe");
        AppartenanceOrganisation ouverte = periode(cheffe, partenaire(), JANVIER);
        repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Ouverture(ouverte));
        repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Terminaison(ouverte.termineeLe(JUILLET)));

        // Act & Assert
        assertThatThrownBy(() -> repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Retrait(ouverte)))
                .isInstanceOf(AppartenanceModifieeEntreTemps.class);
    }

    @Test
    default void doitBornerLHistoriqueADeuxCentsPeriodesLaPlusRecenteDAbord() {
        // Arrange
        Utilisateur cheffe = compte(new LocataireId(UUID.randomUUID()), "cheffe");
        repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Ouverture(periode(cheffe, partenaire(), JANVIER)));
        IntStream.rangeClosed(1, 200).forEach(jour -> repository().appliquer(cheffe.locataire(), SuccessionAppartenances.rattacher(
                repository().enCours(cheffe.locataire(), cheffe.id()), periode(cheffe, partenaire(), JANVIER.plusDays(jour)))));

        // Act
        List<AppartenanceVue> historique = lecture().historique(cheffe.locataire(), cheffe.id());

        // Assert
        assertThat(historique).hasSize(200);
        assertThat(historique.getFirst().debut()).isEqualTo(JANVIER.plusDays(200));
        assertThat(historique.getLast().debut()).isEqualTo(JANVIER.plusDays(1));
    }

    @Test
    default void doitTaireLAppartenanceDUnAutreTenantEtUnSujetInconnu() {
        // Arrange
        Utilisateur cheffe = compte(new LocataireId(UUID.randomUUID()), "cheffe");
        repository().appliquer(cheffe.locataire(), new ChangementAppartenance.Ouverture(periode(cheffe, partenaire(), JANVIER)));
        LocataireId voisin = new LocataireId(UUID.randomUUID());

        // Act
        List<AppartenanceVue> chezLeVoisin = lecture().historique(voisin, cheffe.id());

        // Assert
        assertThat(chezLeVoisin).isEmpty();
        assertThat(repository().enCours(voisin, cheffe.id())).isEmpty();
        assertThat(lecture().cibleDuSujet(voisin, "cheffe", JUILLET)).isEmpty();
        assertThat(lecture().cibleDuSujet(cheffe.locataire(), "inconnu", JUILLET)).isEmpty();
    }

    private static CibleAppartenance partenaire() {
        return new CibleAppartenance.Partenaire(new OrganisationPartenaireId(UUID.randomUUID()));
    }

    private static AppartenanceOrganisation periode(Utilisateur utilisateur, CibleAppartenance cible, LocalDate debut) {
        return new AppartenanceOrganisation(new AppartenanceId(UUID.randomUUID()), utilisateur.locataire(), utilisateur.id(), cible,
                PeriodeAppartenance.depuis(debut));
    }
}
