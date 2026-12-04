package ca.vinaitsolution.vinafoodservice.prevision.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.FacteurPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePrevisionContingents;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePrevisionCorrectionEcarts;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.service.PrevisionPresence;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContextePrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurExplicatif;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Intervalle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumObservations;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.NatureFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Observation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Recommandation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SourceFacteur;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PrevisionFabrique;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePrevision;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquesPrevision;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThat;

/** Stratégies de prévision et application des facteurs déclarés, déterministes et expliquées (VF-16, CA-6 à CA-8 ; ADR 0104). */
class PolitiquesPrevisionTest {

    private static final MinimumObservations TROIS = new MinimumObservations(3);
    private static final FacteurExplicatif CENT_CONTINGENTS =
            new FacteurExplicatif(SourceFacteur.CEDULES, Optional.empty(), "", BigDecimal.valueOf(100), 100);

    private final PolitiquePrevisionContingents contingents = new PolitiquePrevisionContingents();
    private final PolitiquePrevisionCorrectionEcarts correction = new PolitiquePrevisionCorrectionEcarts();
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final SiteId camp = PrevisionFabrique.site();

    @Test
    void doitPrevoirLeNombreDesContingentsSansIntervalle() {
        // Act
        Recommandation recommandation = contingents.prevoir(new ContextePrevision(100, List.of(new Observation(100, 80)), TROIS));

        // Assert
        assertThat(contingents.code()).isEqualTo(CodeStrategie.CONTINGENTS);
        assertThat(recommandation).isEqualTo(new Recommandation(100, Intervalle.ponctuel(100), CodeStrategie.CONTINGENTS, false,
                List.of(CENT_CONTINGENTS)));
    }

    @Test
    void doitCorrigerLePrevuDuRatioMoyenObserveEtEnPublierLeFacteur() {
        // Arrange
        List<Observation> historique = List.of(new Observation(100, 80), new Observation(100, 90), new Observation(100, 100));

        // Act
        Recommandation recommandation = correction.prevoir(new ContextePrevision(100, historique, TROIS));

        // Assert
        assertThat(correction.code()).isEqualTo(CodeStrategie.CORRECTION_ECARTS);
        assertThat(recommandation.valeur()).isEqualTo(90);
        assertThat(recommandation.intervalle()).isEqualTo(new Intervalle(82, 98));
        assertThat(recommandation.repli()).isFalse();
        assertThat(recommandation.facteurs()).containsExactly(CENT_CONTINGENTS,
                new FacteurExplicatif(SourceFacteur.HISTORIQUE, Optional.empty(), "3", new BigDecimal("0.90"), -10));
    }

    @Test
    void doitIgnorerLesJoursSansContingentPrevuDansLHistorique() {
        // Arrange
        List<Observation> historique = List.of(new Observation(0, 12), new Observation(50, 60), new Observation(50, 60),
                new Observation(50, 60));

        // Act
        Recommandation recommandation = correction.prevoir(new ContextePrevision(100, historique, TROIS));

        // Assert
        assertThat(recommandation.valeur()).isEqualTo(120);
        assertThat(recommandation.intervalle()).isEqualTo(Intervalle.ponctuel(120));
        assertThat(recommandation.facteurs()).last().extracting(FacteurExplicatif::detail).isEqualTo("3");
    }

    @Test
    void doitSeReplierSurLesContingentsFauteDObservationsEtLeDire() {
        // Arrange
        List<Observation> historique = List.of(new Observation(100, 80), new Observation(0, 10), new Observation(100, 90));

        // Act
        Recommandation recommandation = correction.prevoir(new ContextePrevision(100, historique, TROIS));

        // Assert
        assertThat(recommandation).isEqualTo(new Recommandation(100, Intervalle.ponctuel(100), CodeStrategie.CONTINGENTS, true,
                List.of(CENT_CONTINGENTS)));
    }

    @Test
    void doitBornerLeMinimumDeLIntervalleAZero() {
        // Arrange
        List<Observation> historique = List.of(new Observation(10, 0), new Observation(10, 30));

        // Act
        Recommandation recommandation = correction.prevoir(new ContextePrevision(10, historique, new MinimumObservations(2)));

        // Assert
        assertThat(recommandation.valeur()).isEqualTo(15);
        assertThat(recommandation.intervalle()).isEqualTo(new Intervalle(0, 30));
    }

    @Test
    void doitRendreLaRecommandationDeLaStrategieSansFacteurDeclare() {
        // Arrange
        ContextePrevision contexte = new ContextePrevision(100, List.of(), TROIS);

        // Act
        Recommandation recommandation = PrevisionPresence.prevoir(contingents, contexte, List.of());

        // Assert
        assertThat(recommandation).isEqualTo(contingents.prevoir(contexte));
    }

    @Test
    void doitAppliquerLaSommeDesEffetsDeclaresEtPublierChacunEnPersonnes() {
        // Arrange
        FacteurPrevision arret = facteur(NatureFacteur.TRAVAUX, -30);
        FacteurPrevision visite = facteur(NatureFacteur.EVENEMENT, 15);
        List<Observation> historique = List.of(new Observation(100, 80), new Observation(100, 90), new Observation(100, 100));

        // Act
        Recommandation recommandation = PrevisionPresence.prevoir(correction, new ContextePrevision(100, historique, TROIS),
                List.of(arret, visite));

        // Assert
        assertThat(recommandation.valeur()).isEqualTo(77);
        assertThat(recommandation.intervalle()).isEqualTo(new Intervalle(70, 83));
        assertThat(recommandation.strategie()).isEqualTo(CodeStrategie.CORRECTION_ECARTS);
        assertThat(recommandation.facteurs()).hasSize(4).element(2).isEqualTo(new FacteurExplicatif(SourceFacteur.TRAVAUX,
                Optional.of(arret.nature().type().valeur()), "Facteur d'essai", BigDecimal.valueOf(-30), -27));
        assertThat(recommandation.facteurs().get(3).effet()).isEqualTo(14);
    }

    @Test
    void doitRefuserUnRegistreAuquelManqueUneStrategieDuTenant() {
        // Arrange
        List<PolitiquePrevision> incomplet = List.of(new PolitiquePrevisionContingents());

        // Act & Assert
        assertThatExceptionOfType(IllegalStateException.class).isThrownBy(() -> new PolitiquesPrevision(incomplet))
                .withMessageContaining("correction-ecarts");
    }

    @Test
    void doitBornerAZeroUnePrevisionDontLesEffetsDepassentMoinsCent() {
        // Arrange
        List<FacteurPrevision> evacuation = List.of(facteur(NatureFacteur.EVENEMENT, -100), facteur(NatureFacteur.TRAVAUX, -50));

        // Act
        Recommandation recommandation = PrevisionPresence.prevoir(contingents, new ContextePrevision(40, List.of(), TROIS),
                evacuation);

        // Assert
        assertThat(recommandation.valeur()).isZero();
        assertThat(recommandation.intervalle()).isEqualTo(Intervalle.ponctuel(0));
        assertThat(recommandation.repli()).isFalse();
    }

    @Test
    void doitRamenerAuProrataLesEffetsPubliesQuandLaBorneSApplique() {
        // Arrange
        List<FacteurPrevision> evacuation = List.of(facteur(NatureFacteur.EVENEMENT, -100), facteur(NatureFacteur.TRAVAUX, -50));

        // Act
        Recommandation recommandation = PrevisionPresence.prevoir(contingents, new ContextePrevision(40, List.of(), TROIS),
                evacuation);

        // Assert
        assertThat(recommandation.facteurs()).extracting(FacteurExplicatif::effet).containsExactly(40, -27, -13);
        assertThat(recommandation.facteurs()).extracting(FacteurExplicatif::valeur).endsWith(BigDecimal.valueOf(-100),
                BigDecimal.valueOf(-50));
    }

    private FacteurPrevision facteur(NatureFacteur nature, int effet) {
        return PrevisionFabrique.facteur(locataire, camp, nature, new PrevisionFabrique.Periode("2026-11-01", "2026-11-30", effet));
    }
}
