package ca.vinaitsolution.vinafoodservice.prevision.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.DemandePopulariteTropVaste;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquePopulariteObservee;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquesPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategiePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ChoixOfferts;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContextePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.EcartSaison;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.EstimationPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetrePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.HistoriquePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ObservationPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PartPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PresencesReference;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SourcePopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PrevisionFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Popularité relative des plats (VF-17, EF-23 ; ADR 0104, 0126) : les réglages et leurs bornes, la configuration des choix, la
 * stratégie {@code parts-observees} et ses paliers de repli, les facteurs publiés et les paramètres versionnés du tenant.
 */
class PopulariteDomaineTest {

    private static final String ID_CASSEROLE = "00000000-0000-4000-8000-000000000001";
    private static final String ID_DESSERT = "00000000-0000-4000-8000-000000000002";
    private static final TypePlatId CASSEROLE = new TypePlatId(UUID.fromString(ID_CASSEROLE));
    private static final TypePlatId DESSERT = new TypePlatId(UUID.fromString(ID_DESSERT));
    private static final ContingentId JOUR_ETE = new ContingentId(UUID.randomUUID());
    private static final ContingentId NUIT = new ContingentId(UUID.randomUUID());
    private static final SiteId SITE = new SiteId(UUID.randomUUID());
    private static final LocalDate REFERENCE = LocalDate.of(2026, 12, 10);

    private static ObservationPopularite observation(String jour, int casserole, int dessert, ContingentId contingent) {
        return new ObservationPopularite(LocalDate.parse(jour), Map.of(CASSEROLE, BigDecimal.valueOf(casserole),
                DESSERT, BigDecimal.valueOf(dessert)), Set.of(contingent));
    }

    /** Deux services du jour (60/40 et 80/20), un service de nuit (50/50), un service d'été (20/80), un service à un seul choix. */
    private static List<ObservationPopularite> historique() {
        return List.of(observation("2026-12-01", 60, 40, JOUR_ETE), observation("2026-12-02", 80, 20, JOUR_ETE),
                observation("2026-12-03", 50, 50, NUIT), observation("2026-06-01", 20, 80, JOUR_ETE),
                new ObservationPopularite(LocalDate.parse("2026-12-04"), Map.of(CASSEROLE, BigDecimal.TEN), Set.of(JOUR_ETE)));
    }

    private static ContextePopularite contexte(int minimum) {
        return new ContextePopularite(SITE, REFERENCE, ChoixOfferts.de(Set.of(DESSERT, CASSEROLE)),
                new PresencesReference(Set.of(JOUR_ETE), List.of("Équipe de jour"), List.of("14-7")),
                new HistoriquePopularite(LocalDate.parse("2026-01-01"), LocalDate.parse("2026-12-09"), historique()),
                new ContextePopularite.Reglage(new EcartSaison(30), new MinimumPopularite(minimum)));
    }

    private static List<Boolean> retenus(EstimationPopularite estimation) {
        return estimation.facteurs().stream().map(FacteurPopularite::retenu).toList();
    }

    @Test
    void doitEstimerLesPartsDesServicesDeLaMemeSaisonAvecLesMemesContingents() {
        // Arrange
        ContextePopularite contexte = contexte(2);

        // Act
        EstimationPopularite estimation = new PolitiquePopulariteObservee().estimer(contexte);

        // Assert
        assertThat(estimation).extracting(EstimationPopularite::strategie, EstimationPopularite::estimee, EstimationPopularite::repli,
                EstimationPopularite::observations).containsExactly(CodeStrategiePopularite.PARTS_OBSERVEES, true, false, 2);
        assertThat(estimation.parts()).containsExactly(
                new PartPopularite(CASSEROLE, new BigDecimal("70.0"), new BigDecimal("60.0"), new BigDecimal("80.0")),
                new PartPopularite(DESSERT, new BigDecimal("30.0"), new BigDecimal("20.0"), new BigDecimal("40.0")));
        assertThat(retenus(estimation)).containsOnly(true);
    }

    @Test
    void doitPublierLesFacteursDansLOrdreDesSources() {
        // Arrange
        ContextePopularite contexte = contexte(2);

        // Act
        List<FacteurPopularite> facteurs = new PolitiquePopulariteObservee().estimer(contexte).facteurs();

        // Assert
        assertThat(facteurs).extracting(FacteurPopularite::source).containsExactly(SourcePopularite.AUTRES_CHOIX, SourcePopularite.SITE,
                SourcePopularite.SAISON, SourcePopularite.CONTINGENT, SourcePopularite.CEDULE, SourcePopularite.HISTORIQUE,
                SourcePopularite.OBSERVATIONS);
        assertThat(facteurs).extracting(FacteurPopularite::valeurs).containsExactly(
                List.of(ID_CASSEROLE, ID_DESSERT), List.of(SITE.valeur().toString()), List.of("11-10", "01-09"),
                List.of("Équipe de jour"), List.of("14-7"), List.of("2026-01-01", "2026-12-09"), List.of("2"));
    }

    @Test
    void doitAjouterUnFacteurSansToucherAuResteDeLEstimation() {
        // Arrange
        EstimationPopularite estimation = new PolitiquePopulariteObservee().estimer(contexte(2));
        FacteurPopularite exclusions = new FacteurPopularite(SourcePopularite.EXCLUSIONS, true, List.of("3"));

        // Act
        EstimationPopularite completee = estimation.avec(exclusions);

        // Assert
        assertThat(completee.facteurs()).hasSize(estimation.facteurs().size() + 1).endsWith(exclusions);
        assertThat(completee).extracting(EstimationPopularite::strategie, EstimationPopularite::estimee, EstimationPopularite::repli,
                EstimationPopularite::observations, EstimationPopularite::parts).containsExactly(estimation.strategie(),
                estimation.estimee(), estimation.repli(), estimation.observations(), estimation.parts());
        assertThat(estimation.facteurs()).doesNotContain(exclusions);
    }

    @Test
    void doitRelacherDAbordLesContingentsEtLeDire() {
        // Arrange
        ContextePopularite contexte = contexte(3);

        // Act
        EstimationPopularite estimation = new PolitiquePopulariteObservee().estimer(contexte);

        // Assert
        assertThat(estimation).extracting(EstimationPopularite::repli, EstimationPopularite::observations).containsExactly(true, 3);
        assertThat(estimation.parts().getFirst().pourcentage()).isEqualByComparingTo("63.3");
        assertThat(retenus(estimation)).containsExactly(true, true, true, false, false, true, true);
    }

    @Test
    void doitRelacherEnsuiteLaSaisonSansJamaisRelacherLesAutresChoix() {
        // Arrange
        ContextePopularite contexte = contexte(4);

        // Act
        EstimationPopularite estimation = new PolitiquePopulariteObservee().estimer(contexte);

        // Assert
        assertThat(estimation).extracting(EstimationPopularite::estimee, EstimationPopularite::repli, EstimationPopularite::observations)
                .containsExactly(true, true, 4);
        assertThat(estimation.parts()).extracting(PartPopularite::type, PartPopularite::pourcentage)
                .containsExactly(tuple(CASSEROLE, new BigDecimal("52.5")), tuple(DESSERT, new BigDecimal("47.5")));
        assertThat(retenus(estimation)).containsExactly(true, true, false, false, false, true, true);
    }

    @Test
    void doitNePasEstimerSousLeMinimumDObservationsEtLeDire() {
        // Arrange
        ContextePopularite contexte = contexte(5);

        // Act
        EstimationPopularite estimation = new PolitiquePopulariteObservee().estimer(contexte);

        // Assert
        assertThat(estimation).extracting(EstimationPopularite::estimee, EstimationPopularite::repli, EstimationPopularite::observations)
                .containsExactly(false, true, 4);
        assertThat(estimation.parts()).isEmpty();
        assertThat(estimation.facteurs().getLast().valeurs()).containsExactly("4");
    }

    @Test
    void doitBornerLIntervalleEntreZeroEtCent() {
        // Arrange
        List<ObservationPopularite> extremes = List.of(observation("2026-12-01", 1, 0, JOUR_ETE), observation("2026-12-02", 0, 1, JOUR_ETE));
        ContextePopularite contexte = new ContextePopularite(SITE, REFERENCE, ChoixOfferts.de(Set.of(CASSEROLE,
                DESSERT)), PresencesReference.AUCUNE, new HistoriquePopularite(REFERENCE.minusDays(28), REFERENCE.minusDays(1),
                extremes), new ContextePopularite.Reglage(new EcartSaison(30), new MinimumPopularite(1)));

        // Act
        EstimationPopularite estimation = new PolitiquePopulariteObservee().estimer(contexte);

        // Assert
        assertThat(estimation.parts()).allSatisfy(part -> {
            assertThat(part.minimum()).isEqualByComparingTo("0.0");
            assertThat(part.pourcentage()).isEqualByComparingTo("50.0");
            assertThat(part.maximum()).isEqualByComparingTo("100.0");
        });
        assertThat(estimation.repli()).isTrue();
    }

    static Stream<Arguments> saisons() {
        return Stream.of(Arguments.of("2026-12-10", "2025-11-12", true), Arguments.of("2026-12-10", "2026-11-09", false),
                Arguments.of("2026-12-28", "2026-01-05", true), Arguments.of("2026-01-05", "2025-12-28", true),
                Arguments.of("2026-12-10", "2026-06-10", false));
    }

    @ParameterizedTest(name = "{0} et {1} : {2}")
    @MethodSource("saisons")
    void doitReconnaitreLaMemeSaisonAuJourPresQuelleQueSoitLAnnee(String reference, String observe, boolean memeSaison) {
        // Arrange
        EcartSaison ecart = new EcartSaison(30);

        // Act
        boolean reconnue = ecart.memeSaison(LocalDate.parse(reference), LocalDate.parse(observe));

        // Assert
        assertThat(reconnue).isEqualTo(memeSaison);
    }

    static Stream<Arguments> reglagesHorsBornes() {
        List<Arguments> cas = new ArrayList<>();
        for (Integer valeur : new Integer[] {null, 27, 731}) {
            cas.add(Arguments.of((ThrowingCallable) () -> new FenetrePopularite(valeur),
                    new ErreurChamp("fenetreJours", "prevision.popularite.parametres.fenetre-invalide")));
        }
        for (Integer valeur : new Integer[] {null, 6, 92}) {
            cas.add(Arguments.of((ThrowingCallable) () -> new EcartSaison(valeur),
                    new ErreurChamp("ecartSaisonJours", "prevision.popularite.parametres.ecart-saison-invalide")));
        }
        for (Integer valeur : new Integer[] {null, 0, 61}) {
            cas.add(Arguments.of((ThrowingCallable) () -> new MinimumPopularite(valeur),
                    new ErreurChamp("minimumObservations", "prevision.popularite.parametres.minimum-invalide")));
        }
        cas.add(Arguments.of((ThrowingCallable) () -> CodeStrategiePopularite.depuis("au-hasard"),
                new ErreurChamp("strategie", "prevision.popularite.parametres.strategie-inconnue")));
        cas.add(Arguments.of((ThrowingCallable) () -> CodeStrategiePopularite.depuis(null),
                new ErreurChamp("strategie", "prevision.popularite.parametres.strategie-inconnue")));
        return cas.stream();
    }

    @ParameterizedTest
    @MethodSource("reglagesHorsBornes")
    void doitRefuserUnReglageHorsBornesSurSonChamp(ThrowingCallable saisie, ErreurChamp attendue) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(saisie)
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class)).containsExactly(attendue);
    }

    @Test
    void doitAccepterLesReglagesAuxBornes() {
        // Act
        List<Object> reglages = List.of(new FenetrePopularite(28), new FenetrePopularite(730), new EcartSaison(7), new EcartSaison(91),
                new MinimumPopularite(1), new MinimumPopularite(60), CodeStrategiePopularite.depuis("parts-observees"));

        // Assert
        assertThat(reglages).hasSize(7).contains(CodeStrategiePopularite.PARTS_OBSERVEES);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 9})
    void doitRefuserUneConfigurationVideOuDePlusDeHuitTypes(int nombre) {
        // Arrange
        Set<TypePlatId> types = IntStream.range(0, nombre)
                .mapToObj(rang -> new TypePlatId(UUID.randomUUID()))
                .collect(Collectors.toSet());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ChoixOfferts.de(types))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("typesPlat", ChoixOfferts.INVALIDE));
    }

    @Test
    void doitRefuserUneConfigurationAbsente() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> ChoixOfferts.de(null));
    }

    @Test
    void doitOrdonnerLesTypesDUneConfigurationParIdentifiant() {
        // Act
        ChoixOfferts configuration = ChoixOfferts.de(Set.of(DESSERT, CASSEROLE));

        // Assert
        assertThat(configuration.liste()).containsExactly(CASSEROLE, DESSERT);
        assertThat(configuration).isEqualTo(ChoixOfferts.de(Set.of(CASSEROLE, DESSERT)));
    }

    @Test
    void doitRendreUnePartNullePourUnTypeNonOffert() {
        // Arrange
        ObservationPopularite observee = observation("2026-12-01", 3, 1, JOUR_ETE);

        // Act
        BigDecimal part = observee.part(new TypePlatId(UUID.randomUUID()));

        // Assert
        assertThat(part).isZero();
        assertThat(observee.part(CASSEROLE)).isEqualByComparingTo("0.75");
    }

    @Test
    void doitRefuserUnServiceSansPortionServie() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> observation("2026-12-01", 0, 0, JOUR_ETE));
    }

    @Test
    void doitRefuserUnServiceAuxPortionsNegatives() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> observation("2026-12-01", 5, -1, JOUR_ETE));
    }

    @Test
    void doitRefuserUneEstimationSansParts() {
        // Arrange
        List<PartPopularite> aucune = List.of();

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new EstimationPopularite(CodeStrategiePopularite.PARTS_OBSERVEES, true,
                false, 1, aucune, List.of()));
    }

    @Test
    void doitRefuserUneNonEstimationAvecParts() {
        // Arrange
        List<PartPopularite> parts = List.of(new PartPopularite(CASSEROLE, BigDecimal.TEN, BigDecimal.ONE, BigDecimal.TEN));

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new EstimationPopularite(CodeStrategiePopularite.PARTS_OBSERVEES, false,
                true, 1, parts, List.of()));
    }

    @Test
    void doitTrouverLaStrategieParSonCode() {
        // Arrange
        PolitiquePopulariteObservee observee = new PolitiquePopulariteObservee();

        // Act
        PolitiquesPopularite registre = new PolitiquesPopularite(List.of(observee));

        // Assert
        assertThat(registre.strategie(CodeStrategiePopularite.PARTS_OBSERVEES)).isSameAs(observee);
    }

    @Test
    void doitRefuserUnRegistreAuquelManqueUneStrategieOfferte() {
        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new PolitiquesPopularite(List.of()));
    }

    @Test
    void doitDonnerAuTenantSansParametresCeuxParDefautALaVersionZero() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act
        ParametresPopularite parametres = ParametresPopularite.parDefaut(locataire);

        // Assert
        assertThat(parametres.locataire()).isEqualTo(locataire);
        assertThat(parametres.reglage()).isEqualTo(new ParametresPopularite.Reglage(CodeStrategiePopularite.PARTS_OBSERVEES,
                new FenetrePopularite(365), new EcartSaison(45), new MinimumPopularite(5)));
        assertThat(parametres.revision().version()).isEqualTo(VersionAgregat.INITIALE);
    }

    @Test
    void doitRemplacerLeReglageSurLaVersionLue() {
        // Arrange
        ParametresPopularite parametres = ParametresPopularite.parDefaut(new LocataireId(UUID.randomUUID()));
        ParametresPopularite.Reglage reglage = new ParametresPopularite.Reglage(CodeStrategiePopularite.PARTS_OBSERVEES,
                new FenetrePopularite(90), new EcartSaison(21), new MinimumPopularite(3));

        // Act
        parametres.remplacer(reglage, new Modification(VersionAgregat.INITIALE, PrevisionFabrique.AUTEUR, Instant.EPOCH));

        // Assert
        assertThat(parametres.reglage()).isEqualTo(reglage);
        assertThat(parametres.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(parametres.revision().auteur()).contains(PrevisionFabrique.AUTEUR);
    }

    @Test
    void doitRefuserUnRemplacementSurUneVersionDepassee() {
        // Arrange
        ParametresPopularite parametres = ParametresPopularite.parDefaut(new LocataireId(UUID.randomUUID()));
        ParametresPopularite.Reglage reglage = parametres.reglage();

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> parametres.remplacer(reglage,
                new Modification(new VersionAgregat(3), PrevisionFabrique.AUTEUR, Instant.EPOCH)));
    }

    @Test
    void doitNommerLeRefusDUneDemandeTropVaste() {
        // Act
        DemandePopulariteTropVaste refus = new DemandePopulariteTropVaste();

        // Assert
        assertThat(refus.code()).isEqualTo(DemandePopulariteTropVaste.CODE);
    }
}
