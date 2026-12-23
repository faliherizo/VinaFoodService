package ca.vinaitsolution.vinafoodservice.pilotage.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.RenduAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.AnomaliesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.ExporterAnomaliesRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire.ExporterAnomaliesGestionnaire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.FiltrageAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomalieVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomaliesFiltreesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ExportVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ValeurRepasPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.ExportAnomaliesTropVaste;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.doublure.BancAnomalies;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Export CSV des anomalies (VF-83, EF-63) : le fichier reprend exactement la liste filtrée (mêmes filtres, même portée, même ordre,
 * toutes les pages), lue en une seule transaction ; au-delà de 5 000 anomalies, refus explicite plutôt qu'un fichier tronqué.
 */
class ExportAnomaliesPilotageTest {

    private static final Instant MAINTENANT = Instant.parse("2026-12-05T15:00:00Z");
    private static final LocalDate HIER = BancAnomalies.AUJOURDHUI.minusDays(1);

    private final BancAnomalies banc = new BancAnomalies().toutLeTenant();
    private final List<AnomaliesFiltreesVue> rendues = new ArrayList<>();
    private final List<String> langues = new ArrayList<>();
    private final RenduAnomalies rendu = (anomalies, langue) -> {
        rendues.add(anomalies);
        langues.add(langue);
        return "csv".getBytes(StandardCharsets.UTF_8);
    };

    /** Au camp : une présence corrigée quatre fois (avertissement) et, hier au dîner, des portions servies sans présence (critique). */
    @BeforeEach
    void preparer() {
        IntStream.range(0, 5).forEach(rang -> banc.saisir(banc.camp, new BancAnomalies.Saisie(BancAnomalies.PRESENCE, HIER, banc.souper,
                Optional.of(150 + rang), BancAnomalies.CHEF, MAINTENANT.minusSeconds(3_600L - rang * 60L))));
        banc.ajouter(banc.presences, banc.camp, new ValeurRepasPilotageVue(HIER, banc.diner, BigDecimal.ZERO));
        banc.ajouter(banc.portions, banc.camp, new ValeurRepasPilotageVue(HIER, banc.diner, BigDecimal.valueOf(20)));
    }

    private static AnomaliesRequete.Filtres filtres(Optional<String> type, Optional<String> etat) {
        return new AnomaliesRequete.Filtres(Optional.empty(), type, etat, Optional.empty());
    }

    @Test
    void doitExporterToutesLesAnomaliesDeLaListeDansLeMemeOrdreEnUneSeuleLecture() {
        // Arrange
        List<AnomalieVue> liste = banc.anomalies().traiter(new AnomaliesRequete(banc.locataire, filtres(Optional.empty(), Optional.empty()),
                new Pagination(1, 1))).page().elements();
        List<AnomalieVue> suivante = banc.anomalies().traiter(new AnomaliesRequete(banc.locataire, filtres(Optional.empty(),
                Optional.empty()), new Pagination(2, 1))).page().elements();
        int lecturesAvant = banc.lecture.lectures();
        ExporterAnomaliesGestionnaire gestionnaire = new ExporterAnomaliesGestionnaire(banc.filtrage(), banc.horloge, rendu);

        // Act
        ExportVue fichier = gestionnaire.traiter(new ExporterAnomaliesRequete(banc.locataire, filtres(Optional.empty(), Optional.empty()),
                "en-CA"));

        // Assert
        assertThat(fichier.nomFichier()).isEqualTo("anomalies-" + BancAnomalies.AUJOURDHUI.minusDays(13) + ".csv");
        assertThat(fichier.typeMedia()).isEqualTo("text/csv;charset=UTF-8");
        assertThat(fichier.contenu()).isEqualTo("csv".getBytes(StandardCharsets.UTF_8));
        assertThat(langues).containsExactly("en-CA");
        assertThat(rendues).singleElement().satisfies(vue -> {
            assertThat(vue.anomalies()).containsExactly(liste.getFirst(), suivante.getFirst());
            assertThat(vue.aExaminer()).isEqualTo(2);
            assertThat(vue.criteres()).isEqualTo(new AnomaliesFiltreesVue.Criteres(Optional.empty(), Optional.empty(), Optional.empty(),
                    BancAnomalies.AUJOURDHUI.minusDays(13)));
            assertThat(vue.sites()).hasSize(2);
            assertThat(vue.indisponibles()).isEmpty();
        });
        assertThat(banc.lecture.lectures()).isEqualTo(lecturesAvant + 1);
    }

    @Test
    void doitAppliquerLesFiltresDeLaListeEtPublierLesCriteres() {
        // Act
        new ExporterAnomaliesGestionnaire(banc.filtrage(), banc.horloge, rendu).traiter(new ExporterAnomaliesRequete(banc.locataire,
                filtres(Optional.of("CORRECTIONS_REPETEES"), Optional.of("A_EXAMINER")), "fr-CA"));

        // Assert
        assertThat(rendues).singleElement().satisfies(vue -> {
            assertThat(vue.anomalies()).extracting(anomalie -> anomalie.anomalie().type()).containsExactly(TypeAnomalie.CORRECTIONS_REPETEES);
            assertThat(vue.criteres().type()).contains(TypeAnomalie.CORRECTIONS_REPETEES);
            assertThat(vue.criteres().etat()).contains(EtatAnomalie.A_EXAMINER);
        });
    }

    @Test
    void doitRefuserUnFiltreInvalideCommeLaListe() {
        // Arrange
        ExporterAnomaliesGestionnaire gestionnaire = new ExporterAnomaliesGestionnaire(banc.filtrage(), banc.horloge, rendu);
        ExporterAnomaliesRequete requete = new ExporterAnomaliesRequete(banc.locataire, filtres(Optional.of("METEO"), Optional.empty()),
                "fr-CA");

        // Act
        Throwable refus = catchThrowable(() -> gestionnaire.traiter(requete));

        // Assert
        assertThat(refus).isInstanceOf(ValidationEchouee.class);
        assertThat(rendues).isEmpty();
    }

    @Test
    void doitExporterJusquACinqMilleAnomalies() {
        // Arrange
        ExporterAnomaliesGestionnaire limite = new ExporterAnomaliesGestionnaire(retenant(ExporterAnomaliesGestionnaire.LIGNES_MAX),
                banc.horloge, rendu);
        ExporterAnomaliesRequete requete = new ExporterAnomaliesRequete(banc.locataire, filtres(Optional.empty(), Optional.empty()), "fr-CA");

        // Act
        ExportVue fichier = limite.traiter(requete);

        // Assert
        assertThat(fichier.nomFichier()).isEqualTo("anomalies-2026-11-22.csv");
        assertThat(rendues).singleElement().satisfies(vue -> assertThat(vue.anomalies()).hasSize(ExporterAnomaliesGestionnaire.LIGNES_MAX));
    }

    @Test
    void doitRefuserPlusDeCinqMilleAnomaliesSansRendreDeFichier() {
        // Arrange
        ExporterAnomaliesGestionnaire excedent = new ExporterAnomaliesGestionnaire(retenant(ExporterAnomaliesGestionnaire.LIGNES_MAX + 1),
                banc.horloge, rendu);
        ExporterAnomaliesRequete requete = new ExporterAnomaliesRequete(banc.locataire, filtres(Optional.empty(), Optional.empty()), "fr-CA");

        // Act
        Throwable refus = catchThrowable(() -> excedent.traiter(requete));

        // Assert
        assertThat(refus).isInstanceOf(ExportAnomaliesTropVaste.class);
        assertThat(rendues).isEmpty();
    }

    /** Lecture qui retient {@code nombre} fois la même anomalie, sans détection. */
    private FiltrageAnomalies retenant(int nombre) {
        AnomalieVue vue = new AnomalieVue(new Anomalie(new Anomalie.Constat(TypeAnomalie.CORRECTIONS_REPETEES, GraviteAlerte.AVERTISSEMENT,
                "r"), banc.camp, new Anomalie.Objet(NatureObjetAnomalie.PRESENCE, "k", "Dîner"), HIER, List.of(), Set.of()), "Camp",
                EtatAnomalie.A_EXAMINER);
        return new FiltrageAnomalies(banc.calcul(), banc.lecture) {
            @Override
            public AnomaliesFiltreesVue filtrer(LocataireId locataire, AnomaliesFiltreesVue.Criteres criteres) {
                return new AnomaliesFiltreesVue(new AnomaliesFiltreesVue.Criteres(Optional.of(UUID.randomUUID()), Optional.empty(),
                        Optional.empty(), LocalDate.of(2026, 11, 22)), Collections.nCopies(nombre, vue), nombre, List.of(), Set.of());
            }
        };
    }
}
