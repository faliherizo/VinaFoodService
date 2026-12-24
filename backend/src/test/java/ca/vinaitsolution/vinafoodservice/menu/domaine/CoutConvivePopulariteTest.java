package ca.vinaitsolution.vinafoodservice.menu.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ParametresCoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvivePartsEgales;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCoutConvivePopularite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreCoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutConvive;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MontantPrevu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Ponderation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepartitionObservee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasAChiffrer;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/**
 * Coût par convive pondéré par la popularité observée (VF-89, ADR 0204, suite des ADR 0121 et 0170), registre des stratégies et
 * stratégie retenue par le tenant (ADR 0005).
 */
class CoutConvivePopulariteTest {

    private final PolitiqueCoutConvivePopularite popularite = new PolitiqueCoutConvivePopularite();
    private final TypePlatId plat = CompositionFabrique.typePlat();
    private final TypePlatId dessert = CompositionFabrique.typePlat();
    private final RecetteId poulet = CompositionFabrique.recette();
    private final RecetteId saumon = CompositionFabrique.recette();
    private final RecetteId tarte = CompositionFabrique.recette();

    @Test
    void doitPondererLeCoutParLaPartPrevueDuTypePartageeEntreSesMets() {
        // Arrange
        RepasAChiffrer repas = new RepasAChiffrer(List.of(choix(poulet, plat, "6.00"), choix(saumon, plat, "10.00"), choix(tarte, dessert,
                "2.00")), Optional.of(Map.of(plat, new BigDecimal("0.8"), dessert, new BigDecimal("0.2"))));

        // Act
        CoutConvive cout = popularite.coutParConvive(repas);

        // Assert
        assertThat(cout.ponderation()).isEqualTo(Ponderation.POPULARITE);
        assertThat(cout.montant().exact()).isEqualByComparingTo("6.8");
        assertThat(cout.montant().estPartiel()).isFalse();
        assertThat(cout.parts()).usingElementComparator(BigDecimal::compareTo).containsExactly(new BigDecimal("0.4"),
                new BigDecimal("0.4"), new BigDecimal("0.2"));
    }

    @Test
    void doitGarderLaPartDUnMetsSansCoutEtRendreUnMinimum() {
        // Arrange
        RepasAChiffrer repas = new RepasAChiffrer(List.of(choix(poulet, plat, "6.00"), new RepasAChiffrer.Choix(tarte, Optional.of(dessert),
                Optional.empty())), Optional.of(Map.of(plat, new BigDecimal("0.75"), dessert, new BigDecimal("0.25"))));

        // Act
        CoutConvive cout = popularite.coutParConvive(repas);

        // Assert
        assertThat(cout.montant()).satisfies(montant -> {
            assertThat(montant.exact()).isEqualByComparingTo("4.5");
            assertThat(montant.estPartiel()).isTrue();
        });
        assertThat(cout.parts()).usingElementComparator(BigDecimal::compareTo).containsExactly(new BigDecimal("0.75"),
                new BigDecimal("0.25"));
    }

    @Test
    void doitRendreUnMontantPartielSiUnCoutPondereLEst() {
        // Arrange
        RepasAChiffrer repas = new RepasAChiffrer(List.of(new RepasAChiffrer.Choix(poulet, Optional.of(plat),
                Optional.of(new CoutMets(new BigDecimal("6.00"), true))), choix(tarte, dessert, "2.00")),
                Optional.of(Map.of(plat, new BigDecimal("0.5"), dessert, new BigDecimal("0.5"))));

        // Act
        CoutConvive cout = popularite.coutParConvive(repas);

        // Assert
        assertThat(cout.montant().estPartiel()).isTrue();
        assertThat(cout.ponderation()).isEqualTo(Ponderation.POPULARITE);
    }

    @Test
    void doitRevenirAuxPartsEgalesSansPopulariteEstimee() {
        // Arrange
        RepasAChiffrer repas = new RepasAChiffrer(List.of(choix(poulet, plat, "6.00"), choix(tarte, dessert, "2.00")), Optional.empty());

        // Act
        CoutConvive cout = popularite.coutParConvive(repas);

        // Assert
        assertThat(cout.ponderation()).isEqualTo(Ponderation.PARTS_EGALES);
        assertThat(cout.montant()).isEqualTo(new MontantPrevu(new BigDecimal("4.00"), false));
    }

    @Test
    void doitRevenirAuxPartsEgalesSiUnChoixNAPasDeType() {
        // Arrange
        RepasAChiffrer sansType = new RepasAChiffrer(List.of(choix(poulet, plat, "6.00"), new RepasAChiffrer.Choix(tarte, Optional.empty(),
                Optional.of(new CoutMets(new BigDecimal("2.00"), false)))), Optional.of(prevues()));

        // Act
        CoutConvive coutSansType = popularite.coutParConvive(sansType);

        // Assert
        assertThat(coutSansType.ponderation()).isEqualTo(Ponderation.PARTS_EGALES);
    }

    @Test
    void doitRevenirAuxPartsEgalesSiUnSeulTypeEstOffert() {
        // Arrange
        RepasAChiffrer unSeulType = new RepasAChiffrer(List.of(choix(poulet, plat, "6.00"), choix(saumon, plat, "10.00")),
                Optional.of(prevues()));

        // Act
        CoutConvive coutUnSeulType = popularite.coutParConvive(unSeulType);

        // Assert
        assertThat(coutUnSeulType.ponderation()).isEqualTo(Ponderation.PARTS_EGALES);
        assertThat(coutUnSeulType.montant().exact()).isEqualByComparingTo("8");
    }

    private Map<TypePlatId, BigDecimal> prevues() {
        return Map.of(plat, new BigDecimal("0.8"), dessert, new BigDecimal("0.2"));
    }

    @Test
    void doitRevenirAuxPartsEgalesSiAucunePartPrevueNEstPositive() {
        // Arrange
        RepasAChiffrer repas = new RepasAChiffrer(List.of(choix(poulet, plat, "6.00"), choix(tarte, dessert, "2.00")),
                Optional.of(Map.of(plat, BigDecimal.ZERO)));

        // Act
        CoutConvive cout = popularite.coutParConvive(repas);

        // Assert
        assertThat(cout.ponderation()).isEqualTo(Ponderation.PARTS_EGALES);
    }

    @Test
    void doitPublierSonCodeEtLirePopularite() {
        // Act
        String code = popularite.code();

        // Assert
        assertThat(code).isEqualTo("popularite-observee");
        assertThat(popularite.litPopularite()).isTrue();
    }

    @Test
    void doitPondererLesChoixParLaRegleDeLaRepartitionObservee() {
        // Act
        Optional<Map<RecetteId, BigDecimal>> parts = RepartitionObservee.ponderer(List.of(poulet, tarte), Map.of(poulet, plat, tarte, dessert),
                Map.of(plat, new BigDecimal("0.6"), dessert, new BigDecimal("0.4")));

        // Assert
        assertThat(parts).get().satisfies(lues -> assertThat(lues.get(poulet)).isEqualByComparingTo("0.6"));
    }

    @Test
    void doitNeRienPondererQuandUnChoixNAPasDeType() {
        // Act
        Optional<Map<RecetteId, BigDecimal>> sansType = RepartitionObservee.ponderer(List.of(poulet, tarte), Map.of(poulet, plat),
                Map.of(plat, BigDecimal.ONE));

        // Assert
        assertThat(sansType).isEmpty();
    }

    @Test
    void doitOffrirLesStrategiesDansLOrdreEtRevenirAuxPartsEgalesPourUnCodeInconnu() {
        // Arrange
        RegistreCoutConvive registre = new RegistreCoutConvive(List.of(new PolitiqueCoutConvivePartsEgales(), popularite));

        // Act
        PolitiqueCoutConvive inconnue = registre.appliquee("retiree");

        // Assert
        assertThat(inconnue.code()).isEqualTo(PolitiqueCoutConvivePartsEgales.CODE);
        assertThat(registre.appliquee(PolitiqueCoutConvivePopularite.CODE)).isSameAs(popularite);
        assertThat(registre.strategie("retiree")).isEmpty();
        assertThat(registre.strategies()).extracting(PolitiqueCoutConvive::code).containsExactly("parts-egales", "popularite-observee");
    }

    @Test
    void doitRefuserUnRegistreSansPartsEgales() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new RegistreCoutConvive(List.of(popularite)));
    }

    @Test
    void doitRefuserUnRegistreAvecUneStrategieEnDouble() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new RegistreCoutConvive(List.of(new PolitiqueCoutConvivePartsEgales(),
                popularite, new PolitiqueCoutConvivePopularite())));
    }

    @Test
    void doitDonnerLesPartsEgalesALaVersionZeroAUnTenantQuiNARienFixe() {
        // Arrange
        LocataireId locataire = new LocataireId(java.util.UUID.randomUUID());

        // Act
        ParametresCoutConvive parDefaut = ParametresCoutConvive.parDefaut(locataire);

        // Assert
        assertThat(parDefaut.strategie()).isEqualTo(PolitiqueCoutConvivePartsEgales.CODE);
        assertThat(parDefaut.revision().version()).isEqualTo(VersionAgregat.INITIALE);
    }

    @Test
    void doitVersionnerLeRemplacementDeLaStrategie() {
        // Arrange
        ParametresCoutConvive parDefaut = ParametresCoutConvive.parDefaut(new LocataireId(java.util.UUID.randomUUID()));

        // Act
        ParametresCoutConvive remplaces = parDefaut.remplacer(PolitiqueCoutConvivePopularite.CODE,
                CompositionFabrique.modification(0, CompositionFabrique.CHEF));

        // Assert
        assertThat(remplaces.strategie()).isEqualTo(PolitiqueCoutConvivePopularite.CODE);
        assertThat(remplaces.revision().version()).isEqualTo(new VersionAgregat(1));
        assertThat(remplaces.revision().auteur()).contains(CompositionFabrique.CHEF);
    }

    @ParameterizedTest(name = "{index}")
    @MethodSource("incompletes")
    void doitRefuserDesValeursIncompletes(ThrowingCallable construction) {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(construction);
    }

    static Stream<ThrowingCallable> incompletes() {
        LocataireId locataire = new LocataireId(java.util.UUID.randomUUID());
        RecetteId recette = CompositionFabrique.recette();
        return Stream.of(() -> new ParametresCoutConvive(null, "parts-egales", null), () -> new ParametresCoutConvive(locataire, null, null),
                () -> new ParametresCoutConvive(locataire, "parts-egales", null),
                () -> new CoutConvive(null, List.of(), Ponderation.PARTS_EGALES), () -> new CoutConvive(MontantPrevu.NUL, List.of(), null),
                () -> new RepasAChiffrer.Choix(null, Optional.empty(), Optional.empty()),
                () -> new RepasAChiffrer.Choix(recette, null, Optional.empty()),
                () -> new RepasAChiffrer.Choix(recette, Optional.empty(), null), () -> new RepasAChiffrer(List.of(), null));
    }

    private static RepasAChiffrer.Choix choix(RecetteId recette, TypePlatId type, String montant) {
        return new RepasAChiffrer.Choix(recette, Optional.of(type), Optional.of(new CoutMets(new BigDecimal(montant), false)));
    }
}
