package ca.vinaitsolution.vinafoodservice.prevision.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiqueQuantitesConsommationObservee;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiqueQuantitesPartsPrevues;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiquesQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategieQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ConsommationObservee;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContexteQuantite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FacteurQuantite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.FenetreQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Frequentation;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.Intervalle;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.MinimumQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.OriginePart;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PartMets;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.PartPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.QuantiteRecommandee;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SourceQuantite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SurplusMets;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.prevision.doublure.PrevisionFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.tuple;

/**
 * Quantités recommandées par mets (VF-18, EF-25, EF-64 ; ADR 0104, 0138) : part du mets, consommation observée, surplus, calcul
 * commun expliqué (les effets s'additionnent en la quantité), stratégies et leur registre, paramètres versionnés.
 *
 * <p>Repas de référence : 148 présences prévues (130 à 165) ; le sauté partage avec un autre mets la part des casseroles, 60 %
 * (50 à 70) ; 1 100 portions servies pour 1 000 présents sur 10 services (1,1 portion par convive) ; 6 portions de sauté en surplus.
 */
class QuantitesDomaineTest {

    private static final TypePlatId CASSEROLE = new TypePlatId(UUID.randomUUID());
    private static final Frequentation FREQUENTATION = new Frequentation(148, new Intervalle(130, 165));
    private static final PartMets PART = PartMets.duType(new PartPopularite(CASSEROLE, new BigDecimal("60.0"), new BigDecimal("50.0"),
            new BigDecimal("70.0")), 2);
    private static final ConsommationObservee CONSOMMATION = new ConsommationObservee(BigDecimal.valueOf(1100), 1000, 10);
    private static final MinimumQuantites MINIMUM = new MinimumQuantites(5);

    private static ContexteQuantite contexte(PartMets part, ConsommationObservee consommation, SurplusMets surplus) {
        return new ContexteQuantite(FREQUENTATION, part, consommation, surplus, MINIMUM);
    }

    private static final ContexteQuantite REFERENCE = contexte(PART, CONSOMMATION, new SurplusMets(BigDecimal.valueOf(6), true));

    @Test
    void doitPartagerLaPartDuTypeEntreSesMets() {
        // Act
        PartMets part = PartMets.duType(new PartPopularite(CASSEROLE, new BigDecimal("60.0"), new BigDecimal("50.0"),
                new BigDecimal("70.0")), 2);

        // Assert
        assertThat(part).isEqualTo(new PartMets(new BigDecimal("30.00"), new BigDecimal("25.00"), new BigDecimal("35.00"),
                OriginePart.POPULARITE));
    }

    @Test
    void doitDonnerDesPartsEgalesFauteDePopulariteEstimee() {
        // Act
        PartMets part = PartMets.egale(3, 2);

        // Assert
        assertThat(part).isEqualTo(new PartMets(new BigDecimal("16.67"), new BigDecimal("16.67"), new BigDecimal("16.67"),
                OriginePart.PARTS_EGALES));
    }

    @Test
    void doitRefuserUnPartageEntreAucunMets() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> PartMets.egale(0, 1));
    }

    @Test
    void doitRefuserUnePartIncoherente() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new PartMets(BigDecimal.TEN, BigDecimal.TEN, BigDecimal.ONE,
                OriginePart.POPULARITE));
    }

    @Test
    void doitRefuserUnePartNegative() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new PartMets(BigDecimal.ONE, BigDecimal.ONE.negate(), BigDecimal.ONE,
                OriginePart.POPULARITE));
    }

    @Test
    void doitConvertirUnPourcentageEnFraction() {
        // Act
        BigDecimal fraction = PartMets.fraction(new BigDecimal("16.67"));

        // Assert
        assertThat(fraction).isEqualByComparingTo("0.1667");
    }

    @Test
    void doitRapporterLesPortionsServiesAuxPresents() {
        // Act
        Optional<BigDecimal> parConvive = CONSOMMATION.parConvive(MINIMUM);

        // Assert
        assertThat(parConvive).contains(new BigDecimal("1.1000"));
    }

    @Test
    void doitTairLaConsommationSousLeMinimumDObservations() {
        // Act
        Optional<BigDecimal> parConvive = new ConsommationObservee(BigDecimal.TEN, 10, 4).parConvive(MINIMUM);

        // Assert
        assertThat(parConvive).isEmpty();
    }

    @Test
    void doitTairLaConsommationSansPresent() {
        // Act
        Optional<BigDecimal> parConvive = new ConsommationObservee(BigDecimal.TEN, 0, 5).parConvive(MINIMUM);

        // Assert
        assertThat(parConvive).isEmpty();
    }

    @Test
    void doitPartirDAucuneConsommation() {
        // Act
        ConsommationObservee aucune = ConsommationObservee.aucune();

        // Assert
        assertThat(aucune).isEqualTo(new ConsommationObservee(BigDecimal.ZERO, 0, 0));
    }

    static Stream<ThrowingCallable> valeursNegatives() {
        return Stream.of(() -> new ConsommationObservee(BigDecimal.ONE.negate(), 1, 1), () -> new ConsommationObservee(BigDecimal.ONE, -1, 1),
                () -> new ConsommationObservee(BigDecimal.ONE, 1, -1), () -> new Frequentation(-1, new Intervalle(0, 0)),
                () -> new SurplusMets(BigDecimal.ONE.negate(), true));
    }

    @ParameterizedTest
    @MethodSource("valeursNegatives")
    void doitRefuserUneValeurNegative(ThrowingCallable construction) {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(construction);
    }

    @Test
    void doitPartirDAucunSurplus() {
        // Act
        SurplusMets aucun = SurplusMets.aucun();

        // Assert
        assertThat(aucun).isEqualTo(new SurplusMets(BigDecimal.ZERO, false));
    }

    @Test
    void doitRecommanderPresencesFoisPartFoisConsommationMoinsLeSurplus() {
        // Act
        QuantiteRecommandee quantite = new PolitiqueQuantitesConsommationObservee().recommander(REFERENCE);

        // Assert
        assertThat(quantite.portions()).isEqualTo(43);
        assertThat(quantite.intervalle()).isEqualTo(new Intervalle(30, 58));
        assertThat(quantite.strategie()).isEqualTo(CodeStrategieQuantites.CONSOMMATION_OBSERVEE);
        assertThat(quantite.repli()).isFalse();
    }

    @Test
    void doitPublierDesFacteursDontLesEffetsSAdditionnentEnLaQuantite() {
        // Act
        QuantiteRecommandee quantite = new PolitiqueQuantitesConsommationObservee().recommander(REFERENCE);

        // Assert
        assertThat(quantite.facteurs()).extracting(FacteurQuantite::source, FacteurQuantite::retenu, FacteurQuantite::effet,
                FacteurQuantite::observations).containsExactly(tuple(SourceQuantite.FREQUENTATION, true, 148, 0),
                tuple(SourceQuantite.POPULARITE, true, -104, 0), tuple(SourceQuantite.CONSOMMATION, true, 5, 10),
                tuple(SourceQuantite.SURPLUS, true, -6, 0));
        assertThat(quantite.facteurs()).extracting(FacteurQuantite::valeur).map(BigDecimal::toPlainString)
                .containsExactly("148", "30.00", "1.10", "6");
        assertThat(quantite.facteurs().stream().mapToInt(FacteurQuantite::effet).sum()).isEqualTo(quantite.portions());
    }

    @Test
    void doitSeReplierSurUnePortionParConviveSousLeMinimumDObservations() {
        // Arrange
        ContexteQuantite peuObserve = contexte(PART, new ConsommationObservee(BigDecimal.valueOf(330), 300, 3),
                new SurplusMets(BigDecimal.valueOf(6), true));

        // Act
        QuantiteRecommandee quantite = new PolitiqueQuantitesConsommationObservee().recommander(peuObserve);

        // Assert
        assertThat(quantite.portions()).isEqualTo(38);
        assertThat(quantite.repli()).isTrue();
        assertThat(quantite.facteurs().get(2)).isEqualTo(new FacteurQuantite(SourceQuantite.CONSOMMATION, false, new BigDecimal("1.00"),
                0, 3));
    }

    @Test
    void doitIgnorerLaConsommationAvecLesPartsPrevues() {
        // Act
        QuantiteRecommandee quantite = new PolitiqueQuantitesPartsPrevues().recommander(REFERENCE);

        // Assert
        assertThat(quantite.portions()).isEqualTo(38);
        assertThat(quantite.intervalle()).isEqualTo(new Intervalle(27, 52));
        assertThat(quantite.strategie()).isEqualTo(CodeStrategieQuantites.PARTS_PREVUES);
        assertThat(quantite.repli()).isFalse();
        assertThat(quantite.facteurs().get(2).retenu()).isFalse();
    }

    @Test
    void doitPublierSansLesDeduireLesSurplusQueLeTenantNeDeduitPas() {
        // Arrange
        ContexteQuantite sansDeduction = contexte(PART, CONSOMMATION, new SurplusMets(BigDecimal.valueOf(6), false));

        // Act
        QuantiteRecommandee quantite = new PolitiqueQuantitesConsommationObservee().recommander(sansDeduction);

        // Assert
        assertThat(quantite.portions()).isEqualTo(49);
        assertThat(quantite.facteurs().get(3)).isEqualTo(new FacteurQuantite(SourceQuantite.SURPLUS, false, BigDecimal.valueOf(6), 0, 0));
    }

    @Test
    void doitNeJamaisRecommanderMoinsQueZeroQuandLeSurplusSuffit() {
        // Arrange
        ContexteQuantite couvert = new ContexteQuantite(new Frequentation(10, new Intervalle(8, 12)), PartMets.duType(
                new PartPopularite(CASSEROLE, BigDecimal.valueOf(100), BigDecimal.valueOf(100), BigDecimal.valueOf(100)), 1),
                ConsommationObservee.aucune(), new SurplusMets(BigDecimal.valueOf(20), true), MINIMUM);

        // Act
        QuantiteRecommandee quantite = new PolitiqueQuantitesPartsPrevues().recommander(couvert);

        // Assert
        assertThat(quantite.portions()).isZero();
        assertThat(quantite.intervalle()).isEqualTo(new Intervalle(0, 2));
        assertThat(quantite.facteurs().get(3).effet()).isEqualTo(-10);
    }

    @Test
    void doitDireRepliUnePartEgaleFauteDePopularite() {
        // Arrange
        ContexteQuantite sansPopularite = contexte(PartMets.egale(2, 1), CONSOMMATION, SurplusMets.aucun());

        // Act
        QuantiteRecommandee quantite = new PolitiqueQuantitesPartsPrevues().recommander(sansPopularite);

        // Assert
        assertThat(quantite.portions()).isEqualTo(74);
        assertThat(quantite.repli()).isTrue();
        assertThat(quantite.facteurs().get(1).retenu()).isFalse();
    }

    @Test
    void doitRefuserUneQuantiteSousSonIntervalle() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new QuantiteRecommandee(5, new Intervalle(6, 8),
                CodeStrategieQuantites.PARTS_PREVUES, false, List.of()));
    }

    @Test
    void doitRefuserUneQuantiteAuDessusDeSonIntervalle() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new QuantiteRecommandee(9, new Intervalle(6, 8),
                CodeStrategieQuantites.PARTS_PREVUES, false, List.of()));
    }

    @Test
    void doitLireChaqueStrategieParSonCode() {
        // Act
        List<CodeStrategieQuantites> codes = List.of(CodeStrategieQuantites.depuis("parts-prevues"),
                CodeStrategieQuantites.depuis("consommation-observee"));

        // Assert
        assertThat(codes).containsExactly(CodeStrategieQuantites.PARTS_PREVUES, CodeStrategieQuantites.CONSOMMATION_OBSERVEE);
    }

    static Stream<Arguments> reglagesHorsBornes() {
        List<Arguments> cas = new ArrayList<>();
        for (Integer valeur : new Integer[] {null, 6, 366}) {
            cas.add(Arguments.of((ThrowingCallable) () -> new FenetreQuantites(valeur),
                    new ErreurChamp("fenetreJours", "prevision.quantites.parametres.fenetre-invalide")));
        }
        for (Integer valeur : new Integer[] {null, 0, 61}) {
            cas.add(Arguments.of((ThrowingCallable) () -> new MinimumQuantites(valeur),
                    new ErreurChamp("minimumObservations", "prevision.quantites.parametres.minimum-invalide")));
        }
        cas.add(Arguments.of((ThrowingCallable) () -> CodeStrategieQuantites.depuis("moyenne"),
                new ErreurChamp("strategie", "prevision.quantites.parametres.strategie-inconnue")));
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
        List<Object> reglages = List.of(new FenetreQuantites(7), new FenetreQuantites(365), new MinimumQuantites(1),
                new MinimumQuantites(60));

        // Assert
        assertThat(reglages).hasSize(4);
    }

    @Test
    void doitTrouverChaqueStrategieEnregistree() {
        // Arrange
        PolitiqueQuantitesPartsPrevues parts = new PolitiqueQuantitesPartsPrevues();
        PolitiquesQuantites registre = new PolitiquesQuantites(List.of(parts, new PolitiqueQuantitesConsommationObservee()));

        // Act
        Object trouvee = registre.strategie(CodeStrategieQuantites.PARTS_PREVUES);

        // Assert
        assertThat(trouvee).isSameAs(parts);
    }

    @Test
    void doitExigerUneImplementationPourChaqueStrategieOfferte() {
        // Arrange
        List<ca.vinaitsolution.vinafoodservice.prevision.domaine.politique.PolitiqueQuantites> incompletes =
                List.of(new PolitiqueQuantitesPartsPrevues());

        // Act & Assert
        assertThatIllegalStateException().isThrownBy(() -> new PolitiquesQuantites(incompletes))
                .withMessageContaining("consommation-observee");
    }

    @Test
    void doitPartirDesParametresParDefautALaVersionZero() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());

        // Act
        ParametresQuantites parametres = ParametresQuantites.parDefaut(locataire);

        // Assert
        assertThat(parametres.locataire()).isEqualTo(locataire);
        assertThat(parametres.reglage()).isEqualTo(new ParametresQuantites.Reglage(CodeStrategieQuantites.CONSOMMATION_OBSERVEE,
                new FenetreQuantites(56), new MinimumQuantites(5), false));
        assertThat(parametres.revision().version()).isEqualTo(VersionAgregat.INITIALE);
    }

    @Test
    void doitRemplacerLeReglageSurLaVersionLue() {
        // Arrange
        ParametresQuantites parametres = ParametresQuantites.parDefaut(new LocataireId(UUID.randomUUID()));
        ParametresQuantites.Reglage nouveau = new ParametresQuantites.Reglage(CodeStrategieQuantites.PARTS_PREVUES,
                new FenetreQuantites(28), new MinimumQuantites(3), true);

        // Act
        parametres.remplacer(nouveau, new Modification(VersionAgregat.INITIALE, PrevisionFabrique.AUTEUR,
                Instant.parse("2026-11-20T15:00:00Z")));

        // Assert
        assertThat(parametres.reglage()).isEqualTo(nouveau);
        assertThat(parametres.revision().version().numero()).isEqualTo(1);
    }

    @Test
    void doitRefuserUnRemplacementSurUneVersionDepassee() {
        // Arrange
        ParametresQuantites parametres = ParametresQuantites.parDefaut(new LocataireId(UUID.randomUUID()));
        Modification perimee = new Modification(new VersionAgregat(3), PrevisionFabrique.AUTEUR, Instant.parse("2026-11-20T15:00:00Z"));

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> parametres.remplacer(parametres.reglage(), perimee));
    }
}
