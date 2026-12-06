package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.politique.PolitiqueOffreLaMoinsChere;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.politique.PolitiqueRepartitionPartsEgales;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.service.CalculBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.service.PreparationLignes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ArticleId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CompositionRecette;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Conditionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Contribution;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ConversionsDenree;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.IngredientInconvertible;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.IngredientRecette;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.LigneCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MenuDuJour;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.OffreFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PeriodeBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RapportBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RepasDate;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.RepasPrevu;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Soldes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SourcesBesoins;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.UniteId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Calcul des besoins et lignes de commande (VF-09, EF-36) : un dîner servi à 20 convives offre le sauté et le poulet à la crème
 * (10 portions chacun) ; le sauté demande 1,5 kg de poulet et 300 ml de lait pour 10 portions, le poulet à la crème 1,5 kg de poulet.
 */
class BesoinsDomaineTest {

    private static final LocalDate LUNDI = LocalDate.of(2026, 12, 7);
    private static final TypeRepasId DINER = new TypeRepasId(UUID.randomUUID());
    private static final UniteId KG = new UniteId(UUID.randomUUID());
    private static final UniteId LITRE = new UniteId(UUID.randomUUID());
    private static final UniteId ML = new UniteId(UUID.randomUUID());
    private static final UniteId PINCEE = new UniteId(UUID.randomUUID());
    private static final DenreeId POULET = new DenreeId(new UUID(0, 1));
    private static final DenreeId LAIT = new DenreeId(new UUID(0, 2));
    private static final DenreeId SEL = new DenreeId(new UUID(0, 3));
    private static final RecetteId SAUTE = new RecetteId(UUID.randomUUID());
    private static final RecetteId POULET_CREME = new RecetteId(UUID.randomUUID());
    private static final Map<DenreeId, ConversionsDenree> DENREES = Map.of(
            POULET, new ConversionsDenree("Poitrine de poulet", KG, Map.of()),
            LAIT, new ConversionsDenree("Lait 2 %", LITRE, Map.of(ML, new BigDecimal("0.001"))));
    private static final Map<RecetteId, CompositionRecette> COMPOSITIONS = Map.of(
            SAUTE, new CompositionRecette(SAUTE, "Sauté", 10, List.of(new IngredientRecette(POULET, new BigDecimal("1.5"), KG),
                    new IngredientRecette(LAIT, new BigDecimal("300"), ML))),
            POULET_CREME, new CompositionRecette(POULET_CREME, "Poulet à la crème", 10,
                    List.of(new IngredientRecette(POULET, new BigDecimal("1.5"), KG))));

    private final CalculBesoins calcul = new CalculBesoins(new PolitiqueRepartitionPartsEgales());

    @Test
    void doitRepartirLesConvivesEntreLesChoixEtCumulerLesJours() {
        // Arrange
        SourcesBesoins sources = sources(new PeriodeBesoins(LUNDI, LUNDI.plusDays(1)),
                List.of(menu(LUNDI, SAUTE, POULET_CREME), menu(LUNDI.plusDays(1), SAUTE, POULET_CREME)),
                Map.of(new RepasDate(LUNDI, DINER), 20, new RepasDate(LUNDI.plusDays(1), DINER), 20), Soldes.AUCUN);

        // Act
        RapportBesoins rapport = calcul.calculer(sources);

        // Assert
        assertThat(rapport.repartition()).isEqualTo(PolitiqueRepartitionPartsEgales.CODE);
        assertThat(rapport.besoins()).extracting(Besoin::nom).containsExactly("Lait 2 %", "Poitrine de poulet");
        Besoin poulet = rapport.besoins().get(1);
        assertThat(poulet.quantites().menus()).isEqualByComparingTo("6");
        assertThat(poulet.contributions()).containsExactly(new Contribution(SAUTE, new BigDecimal("20.000"), new BigDecimal("3.000")),
                new Contribution(POULET_CREME, new BigDecimal("20.000"), new BigDecimal("3.000")));
        assertThat(rapport.besoins().get(0).quantites().menus()).isEqualByComparingTo("0.6");
        assertThat(rapport.lacunes().joursSansMenu()).isEmpty();
        assertThat(poulet.estPartiel()).isFalse();
    }

    @Test
    void doitRetrancherLeStockEtLesQuantitesEnAttenteSansDescendreSousZero() {
        // Arrange
        Soldes soldes = new Soldes(Map.of(POULET, new BigDecimal("1")), Map.of(POULET, new BigDecimal("0.5"), LAIT, new BigDecimal("5")));
        SourcesBesoins sources = sources(new PeriodeBesoins(LUNDI, LUNDI), List.of(menu(LUNDI, SAUTE, POULET_CREME)),
                Map.of(new RepasDate(LUNDI, DINER), 20), soldes);

        // Act
        RapportBesoins rapport = calcul.calculer(sources);

        // Assert
        assertThat(rapport.besoins().get(1).net()).isEqualByComparingTo("1.5");
        assertThat(rapport.besoins().get(0).net()).isEqualByComparingTo("0");
        assertThat(rapport.besoins().get(0).quantites().enAttente()).isEqualByComparingTo("5");
    }

    @Test
    void doitNommerLesJoursSansMenuLesRepasSansPrevisionEtLesRecettesIntrouvables() {
        // Arrange
        RecetteId inconnue = new RecetteId(UUID.randomUUID());
        SourcesBesoins sources = sources(new PeriodeBesoins(LUNDI, LUNDI.plusDays(2)),
                List.of(menu(LUNDI, SAUTE), menu(LUNDI.plusDays(1), inconnue), menu(LUNDI.plusDays(10), SAUTE),
                        new MenuDuJour(LUNDI.plusDays(1), List.of(new RepasPrevu(DINER, List.of(SAUTE))))),
                Map.of(new RepasDate(LUNDI.plusDays(1), DINER), 20), Soldes.AUCUN);

        // Act
        RapportBesoins rapport = calcul.calculer(sources);

        // Assert
        assertThat(rapport.lacunes().joursSansMenu()).containsExactly(LUNDI.plusDays(2));
        assertThat(rapport.lacunes().repasSansPrevision()).containsExactly(new RepasDate(LUNDI, DINER));
        assertThat(rapport.lacunes().recettesIntrouvables()).containsExactly(inconnue);
        assertThat(rapport.besoins()).isEmpty();
    }

    @Test
    void doitIgnorerUnRepasSansChoix() {
        // Arrange
        SourcesBesoins sources = sources(new PeriodeBesoins(LUNDI, LUNDI), List.of(menu(LUNDI)), Map.of(), Soldes.AUCUN);

        // Act
        RapportBesoins rapport = calcul.calculer(sources);

        // Assert
        assertThat(rapport.lacunes().repasSansPrevision()).isEmpty();
        assertThat(rapport.besoins()).isEmpty();
    }

    @Test
    void doitRendreUnBesoinPartielQuandUnIngredientNeSeConvertitPas() {
        // Arrange
        RecetteId sauce = new RecetteId(UUID.randomUUID());
        Map<RecetteId, CompositionRecette> compositions = Map.of(sauce, new CompositionRecette(sauce, "Sauce", 10, List.of(
                new IngredientRecette(LAIT, new BigDecimal("1"), LITRE), new IngredientRecette(LAIT, new BigDecimal("2"), PINCEE),
                new IngredientRecette(SEL, new BigDecimal("1"), PINCEE))));
        SourcesBesoins sources = new SourcesBesoins(new PeriodeBesoins(LUNDI, LUNDI), List.of(menu(LUNDI, sauce)),
                Map.of(new RepasDate(LUNDI, DINER), 10), new SourcesBesoins.Recettes(compositions, DENREES), Soldes.AUCUN);

        // Act
        RapportBesoins rapport = calcul.calculer(sources);

        // Assert
        assertThat(rapport.besoins()).singleElement().satisfies(lait -> {
            assertThat(lait.estPartiel()).isTrue();
            assertThat(lait.quantites().menus()).isEqualByComparingTo("1");
        });
        assertThat(rapport.lacunes().ingredientsInconvertibles()).containsExactly(new IngredientInconvertible(sauce, LAIT),
                new IngredientInconvertible(sauce, SEL));
    }

    @Test
    void doitRendreUnBesoinPartielSansQuantiteQuandAucunIngredientNeSeConvertit() {
        // Arrange
        RecetteId sauce = new RecetteId(UUID.randomUUID());
        Map<RecetteId, CompositionRecette> compositions = Map.of(sauce, new CompositionRecette(sauce, "Sauce", 10,
                List.of(new IngredientRecette(LAIT, new BigDecimal("2"), PINCEE))));
        SourcesBesoins sources = new SourcesBesoins(new PeriodeBesoins(LUNDI, LUNDI), List.of(menu(LUNDI, sauce)),
                Map.of(new RepasDate(LUNDI, DINER), 10), new SourcesBesoins.Recettes(compositions, DENREES), Soldes.AUCUN);

        // Act
        RapportBesoins rapport = calcul.calculer(sources);

        // Assert
        assertThat(rapport.besoins()).singleElement().satisfies(lait -> {
            assertThat(lait.estPartiel()).isTrue();
            assertThat(lait.contributions()).isEmpty();
            assertThat(lait.quantites().menus()).isEqualByComparingTo("0");
        });
    }

    @Test
    void doitOrdonnerDeuxDenreesDeMemeNomParIdentifiant() {
        // Arrange
        RecetteId recette = new RecetteId(UUID.randomUUID());
        Map<DenreeId, ConversionsDenree> denrees = Map.of(SEL, new ConversionsDenree("Sel", KG, Map.of()), POULET,
                new ConversionsDenree("Sel", KG, Map.of()));
        Map<RecetteId, CompositionRecette> compositions = Map.of(recette, new CompositionRecette(recette, "Salée", 1, List.of(
                new IngredientRecette(SEL, BigDecimal.ONE, KG), new IngredientRecette(POULET, BigDecimal.ONE, KG))));
        SourcesBesoins sources = new SourcesBesoins(new PeriodeBesoins(LUNDI, LUNDI), List.of(menu(LUNDI, recette)),
                Map.of(new RepasDate(LUNDI, DINER), 1), new SourcesBesoins.Recettes(compositions, denrees), Soldes.AUCUN);

        // Act
        RapportBesoins rapport = calcul.calculer(sources);

        // Assert
        assertThat(rapport.besoins()).extracting(Besoin::denree).containsExactly(POULET, SEL);
    }

    @Test
    void doitProposerLeBesoinNetArrondiALUniteDeCommandeSuperieureChezLOffreLaMoinsChere() {
        // Arrange
        Besoin poulet = besoin(POULET, "55.5");
        OffreFournisseur caisse = offre(POULET, "N-10", "10", "60");
        OffreFournisseur sac = offre(POULET, "N-02", "2", "14");
        PreparationLignes preparation = new PreparationLignes(new PolitiqueOffreLaMoinsChere());

        // Act
        List<LigneCommandeFournisseur> lignes = preparation.lignes(List.of(poulet, besoin(LAIT, "0"), besoin(SEL, "3")),
                Map.of(POULET, List.of(sac, caisse)));

        // Assert
        assertThat(lignes).singleElement().satisfies(ligne -> {
            assertThat(ligne.article().conditionnement().codeProduit()).isEqualTo("N-10");
            assertThat(ligne.proposee()).isEqualByComparingTo("6");
            assertThat(ligne.commandee().valeur()).isEqualByComparingTo("6");
            assertThat(ligne.montant()).isEqualByComparingTo("360.00");
            assertThat(ligne.denree()).isEqualTo(POULET);
        });
    }

    @Test
    void doitPlafonnerLaQuantiteProposee() {
        // Arrange
        PreparationLignes preparation = new PreparationLignes(new PolitiqueOffreLaMoinsChere());

        // Act
        List<LigneCommandeFournisseur> lignes = preparation.lignes(List.of(besoin(POULET, "500000")),
                Map.of(POULET, List.of(offre(POULET, "N-1", "1", "1"))));

        // Assert
        assertThat(lignes.get(0).proposee()).isEqualByComparingTo("99999");
    }

    @Test
    void doitRetenirLePlusPetitCodeProduitAPrixEgal() {
        // Arrange
        PolitiqueOffreLaMoinsChere politique = new PolitiqueOffreLaMoinsChere();

        // Act
        Optional<OffreFournisseur> retenue = politique.retenir(List.of(offre(POULET, "B", "2", "20"), offre(POULET, "A", "1", "10")));

        // Assert
        assertThat(retenue).map(offre -> offre.conditionnement().codeProduit()).contains("A");
    }

    @ParameterizedTest
    @CsvSource({"20, 2, 10", "10, 3, 3.333", "0, 1, 0"})
    void doitRepartirAPartsEgales(int presences, int choix, String attendu) {
        // Act
        BigDecimal portions = new PolitiqueRepartitionPartsEgales().portions(presences, choix);

        // Assert
        assertThat(portions.setScale(3, RoundingMode.DOWN)).isEqualByComparingTo(attendu);
    }

    @Test
    void doitRefuserUneRepartitionSansChoix() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new PolitiqueRepartitionPartsEgales().portions(10, 0));
    }

    private static Besoin besoin(DenreeId denree, String net) {
        return new Besoin(denree, "Denrée", KG, new Besoin.Quantites(new BigDecimal(net), BigDecimal.ZERO, BigDecimal.ZERO), List.of(),
                false);
    }

    private static OffreFournisseur offre(DenreeId denree, String code, String facteur, String prix) {
        return new OffreFournisseur(new ArticleId(UUID.randomUUID()), denree, new Conditionnement(code, "Format", new BigDecimal(facteur)),
                new BigDecimal(prix));
    }

    private static SourcesBesoins sources(PeriodeBesoins periode, List<MenuDuJour> menus, Map<RepasDate, Integer> presences,
                                          Soldes soldes) {
        return new SourcesBesoins(periode, menus, presences, new SourcesBesoins.Recettes(COMPOSITIONS, DENREES), soldes);
    }

    private static MenuDuJour menu(LocalDate jour, RecetteId... recettes) {
        return new MenuDuJour(jour, List.of(new RepasPrevu(DINER, List.of(recettes))));
    }
}
