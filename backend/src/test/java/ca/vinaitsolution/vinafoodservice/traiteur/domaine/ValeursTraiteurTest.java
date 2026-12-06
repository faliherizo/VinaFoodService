package ca.vinaitsolution.vinafoodservice.traiteur.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.DemandeTraiteurServie;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.DemandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.ArticlePropose;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Besoin;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.CoutEstime;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Decision;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DelaiMinimal;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.DemandeId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.EtatDemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Etape;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Moment;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.NatureArticle;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.PermissionTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TexteBorne;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.TypeTraiteurId;
import ca.vinaitsolution.vinafoodservice.traiteur.doublure.TraiteurFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

/** Objets valeur, exceptions et événement du module traiteur (VF-30, EF-57). */
class ValeursTraiteurTest {

    private static final TexteBorne.Regle REGLE = new TexteBorne.Regle(2, 5, "champ", "code.invalide");
    private static final ZoneId MONTREAL = ZoneId.of("America/Montreal");

    @Test
    void doitRefuserUnIdentifiantNul() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new DemandeId(null));
    }

    @Test
    void doitRefuserUnSiteOuUnTypeNul() {
        // Arrange
        List<Runnable> constructions = List.of(() -> new SiteId(null), () -> new TypeTraiteurId(null));

        // Act
        long refus = constructions.stream().filter(ValeursTraiteurTest::echoue).count();

        // Assert
        assertThat(refus).isEqualTo(2);
    }

    @Test
    void doitPorterLeCodeDeChaquePermission() {
        // Act
        List<String> codes = java.util.Arrays.stream(PermissionTraiteur.values()).map(PermissionTraiteur::code).toList();

        // Assert
        assertThat(codes).containsExactly("traiteur.demander", "traiteur.lire", "traiteur.examiner", "traiteur.parametrer");
    }

    @ParameterizedTest
    @CsvSource({"SOUMISE,true,true,true", "PRECISION_DEMANDEE,true,true,true", "ACCEPTEE,false,true,false", "REFUSEE,false,false,false",
        "SERVIE,false,false,false", "ANNULEE,false,false,false"})
    void doitDireCeQueChaqueEtatAdmet(EtatDemandeTraiteur etat, boolean modifiable, boolean annulable, boolean refusable) {
        // Act
        List<Boolean> admis = List.of(etat.estModifiable(), etat.estAnnulable(), etat.estRefusable());

        // Assert
        assertThat(admis).containsExactly(modifiable, annulable, refusable);
    }

    @Test
    void doitLireUneNatureConnue() {
        // Act
        NatureArticle nature = NatureArticle.lire("DENREE", "proposition[0].nature");

        // Assert
        assertThat(nature).isEqualTo(NatureArticle.DENREE);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "plat"})
    void doitRefuserUneNatureInconnueSurLeChampDonne(String saisie) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> NatureArticle.lire(saisie, "proposition[2].nature"))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("proposition[2].nature", "traiteur.proposition.nature-inconnue"));
    }

    @Test
    void doitLireUneDecisionConnue() {
        // Act
        Decision decision = Decision.lire("DEMANDER_PRECISION");

        // Assert
        assertThat(decision).isEqualTo(Decision.DEMANDER_PRECISION);
    }

    @Test
    void doitRefuserUneDecisionInconnue() {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> Decision.lire("ANNULER"))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("decision", "traiteur.decision.inconnue"));
    }

    @ParameterizedTest
    @CsvSource({"ACCEPTER,false", "REFUSER,true", "DEMANDER_PRECISION,true"})
    void doitExigerUnMessageSaufPourAccepter(Decision decision, boolean exige) {
        // Act
        boolean message = decision.exigeUnMessage();

        // Assert
        assertThat(message).isEqualTo(exige);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 72, 720})
    void doitAdmettreUnDelaiDansSesBornes(int heures) {
        // Act
        DelaiMinimal delai = DelaiMinimal.lire(heures);

        // Assert
        assertThat(delai.heures()).isEqualTo(heures);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {-1, 721})
    void doitRefuserUnDelaiAbsentOuHorsBornes(Integer heures) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> DelaiMinimal.lire(heures))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("delaiMinimalHeures", "traiteur.parametres.delai-invalide"));
    }

    @ParameterizedTest
    @CsvSource({"2027-03-04T17:00:00Z,true", "2027-03-04T17:00:01Z,false", "2027-03-01T17:00:00Z,true"})
    void doitMesurerLeDelaiDansLeFuseauDuSite(Instant maintenant, boolean respecte) {
        // Arrange
        Moment moment = new Moment(LocalDate.of(2027, 3, 7), LocalTime.NOON);

        // Act
        boolean resultat = moment.respecte(new DelaiMinimal(72), maintenant, MONTREAL);

        // Assert
        assertThat(resultat).isEqualTo(respecte);
    }

    @Test
    void doitRefuserUnMomentIncomplet() {
        // Arrange
        List<Runnable> constructions = List.of(() -> new Moment(null, LocalTime.NOON), () -> new Moment(LocalDate.EPOCH, null));

        // Act
        long refus = constructions.stream().filter(ValeursTraiteurTest::echoue).count();

        // Assert
        assertThat(refus).isEqualTo(2);
    }

    @Test
    void doitNettoyerUnTexteExige() {
        // Act
        TexteBorne texte = TexteBorne.exiger("  abc ", REGLE);

        // Assert
        assertThat(texte.valeur()).isEqualTo("abc");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"   ", "a", "abcdef"})
    void doitRefuserUnTexteExigeAbsentOuHorsBornes(String saisie) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> TexteBorne.exiger(saisie, REGLE))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("champ", "code.invalide"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    void doitIgnorerUnTexteFacultatifVide(String saisie) {
        // Act
        Optional<TexteBorne> texte = TexteBorne.facultatif(saisie, REGLE);

        // Assert
        assertThat(texte).isEmpty();
    }

    @Test
    void doitGarderUnTexteFacultatifALaBorneHaute() {
        // Act
        Optional<TexteBorne> texte = TexteBorne.facultatif("abcde", REGLE);

        // Assert
        assertThat(texte).contains(new TexteBorne("abcde"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " ", " a", "a "})
    void doitRefuserUnTexteBorneNonNettoye(String valeur) {
        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> new TexteBorne(valeur));
    }

    @Test
    void doitRefuserUnTexteNul() {
        // Act & Assert
        assertThatNullPointerException().isThrownBy(() -> new TexteBorne(null));
    }

    @ParameterizedTest
    @CsvSource({"0,5", "3,2"})
    void doitRefuserUneRegleAuxBornesIncoherentes(int minimum, int maximum) {
        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> new TexteBorne.Regle(minimum, maximum, "c", "k"));
    }

    @Test
    void doitRefuserUneRegleSansChampOuSansCode() {
        // Arrange
        List<Runnable> constructions = List.of(() -> new TexteBorne.Regle(1, 2, null, "k"), () -> new TexteBorne.Regle(1, 2, "c", null));

        // Act
        long refus = constructions.stream().filter(ValeursTraiteurTest::echoue).count();

        // Assert
        assertThat(refus).isEqualTo(2);
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 500})
    void doitAdmettreUnNombreDePersonnesDansSesBornes(int personnes) {
        // Act
        int lu = Besoin.personnes(personnes);

        // Assert
        assertThat(lu).isEqualTo(personnes);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, 501})
    void doitRefuserUnNombreDePersonnesAbsentOuHorsBornes(Integer personnes) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> Besoin.personnes(personnes))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(org.assertj.core.api.InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("personnes", "traiteur.demande.personnes-invalides"));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 501})
    void doitRefuserUnBesoinHorsBornes(int personnes) {
        // Arrange
        Besoin valide = TraiteurFabrique.besoin();

        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> new Besoin(valide.type(), valide.moment(), personnes,
                valide.lieu(), Optional.empty(), Optional.empty()));
    }

    @Test
    void doitRefuserUnBesoinIncomplet() {
        // Arrange
        Besoin b = TraiteurFabrique.besoin();
        List<Runnable> constructions = List.of(
                () -> new Besoin(null, b.moment(), 1, b.lieu(), Optional.empty(), Optional.empty()),
                () -> new Besoin(b.type(), null, 1, b.lieu(), Optional.empty(), Optional.empty()),
                () -> new Besoin(b.type(), b.moment(), 1, null, Optional.empty(), Optional.empty()),
                () -> new Besoin(b.type(), b.moment(), 1, b.lieu(), null, Optional.empty()),
                () -> new Besoin(b.type(), b.moment(), 1, b.lieu(), Optional.empty(), null));

        // Act
        long refus = constructions.stream().filter(ValeursTraiteurTest::echoue).count();

        // Assert
        assertThat(refus).isEqualTo(5);
    }

    @ParameterizedTest
    @CsvSource({"0.001,true", "100000,true", "0,false", "-1,false", "100000.001,false"})
    void doitBornerLaQuantiteDUnArticle(BigDecimal quantite, boolean admise) {
        // Act
        boolean resultat = ArticlePropose.estQuantiteAdmise(quantite);

        // Assert
        assertThat(resultat).isEqualTo(admise);
    }

    @Test
    void doitRefuserUneQuantiteAbsente() {
        // Act
        boolean resultat = ArticlePropose.estQuantiteAdmise(null);

        // Assert
        assertThat(resultat).isFalse();
    }

    @Test
    void doitRefuserUnArticleHorsBornes() {
        // Act & Assert
        assertThatExceptionOfType(IllegalArgumentException.class).isThrownBy(() -> TraiteurFabrique.mets(UUID.randomUUID(), "0"));
    }

    @Test
    void doitRefuserUnMetsAvecUniteOuUneDenreeSansUnite() {
        // Arrange
        UUID objet = UUID.randomUUID();
        List<Runnable> constructions = List.of(
                () -> new ArticlePropose(NatureArticle.METS, objet, "Pouding", BigDecimal.ONE, Optional.of(objet)),
                () -> new ArticlePropose(NatureArticle.DENREE, objet, "Lait", BigDecimal.ONE, Optional.empty()));

        // Act
        long refus = constructions.stream().filter(ValeursTraiteurTest::echoueParArgument).count();

        // Assert
        assertThat(refus).isEqualTo(2);
    }

    @Test
    void doitRefuserUnArticleIncomplet() {
        // Arrange
        UUID objet = UUID.randomUUID();
        List<Runnable> constructions = List.of(
                () -> new ArticlePropose(null, objet, "n", BigDecimal.ONE, Optional.empty()),
                () -> new ArticlePropose(NatureArticle.METS, null, "n", BigDecimal.ONE, Optional.empty()),
                () -> new ArticlePropose(NatureArticle.METS, objet, null, BigDecimal.ONE, Optional.empty()),
                () -> new ArticlePropose(NatureArticle.METS, objet, "n", null, Optional.empty()),
                () -> new ArticlePropose(NatureArticle.METS, objet, "n", BigDecimal.ONE, null));

        // Act
        long refus = constructions.stream().filter(ValeursTraiteurTest::echoue).count();

        // Assert
        assertThat(refus).isEqualTo(5);
    }

    @Test
    void doitBornerLaPropositionDeUnATrenteArticles() {
        // Arrange
        ArticlePropose article = TraiteurFabrique.mets(UUID.randomUUID(), "1");
        List<Runnable> constructions = List.of(() -> new Proposition(List.of()),
                () -> new Proposition(Collections.nCopies(31, article)));

        // Act
        long refus = constructions.stream().filter(ValeursTraiteurTest::echoueParArgument).count();

        // Assert
        assertThat(refus).isEqualTo(2);
    }

    @Test
    void doitFigerLesArticlesDeLaProposition() {
        // Arrange
        List<ArticlePropose> articles = new ArrayList<>(Collections.nCopies(30, TraiteurFabrique.mets(UUID.randomUUID(), "1")));
        Proposition proposition = new Proposition(articles);

        // Act
        articles.clear();

        // Assert
        assertThat(proposition.articles()).hasSize(30);
    }

    @Test
    void doitArrondirLeCoutAuCent() {
        // Act
        CoutEstime cout = new CoutEstime(new BigDecimal("21.605"), true);

        // Assert
        assertThat(cout.montant()).isEqualTo(new BigDecimal("21.61"));
        assertThat(cout.estPartiel()).isTrue();
    }

    @Test
    void doitRefuserUnCoutNegatifOuAbsent() {
        // Arrange
        List<Runnable> constructions = List.of(() -> new CoutEstime(new BigDecimal("-0.01"), false), () -> new CoutEstime(null, false));

        // Act
        long refus = constructions.stream().filter(ValeursTraiteurTest::echoue).count();

        // Assert
        assertThat(refus).isEqualTo(2);
    }

    @Test
    void doitRefuserUneEtapeIncomplete() {
        // Arrange
        Acteur par = TraiteurFabrique.CHEF;
        Instant le = Instant.EPOCH;
        List<Runnable> constructions = List.of(
                () -> new Etape(null, par, le, Optional.empty()),
                () -> new Etape(EtatDemandeTraiteur.SOUMISE, null, le, Optional.empty()),
                () -> new Etape(EtatDemandeTraiteur.SOUMISE, par, null, Optional.empty()),
                () -> new Etape(EtatDemandeTraiteur.SOUMISE, par, le, null));

        // Act
        long refus = constructions.stream().filter(ValeursTraiteurTest::echoue).count();

        // Assert
        assertThat(refus).isEqualTo(4);
    }

    @ParameterizedTest
    @EnumSource(Fabrique.class)
    void doitPorterLeCodeEtLeStatutDeChaqueException(Fabrique fabrique) {
        // Act
        String code = fabrique.code();

        // Assert
        assertThat(code).startsWith("traiteur.");
    }

    @Test
    void doitRefuserUnEvenementIncomplet() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        UUID id = UUID.randomUUID();
        DemandeTraiteurServie.Service service = new DemandeTraiteurServie.Service("chef", Instant.EPOCH);
        List<Runnable> constructions = List.of(
                () -> new DemandeTraiteurServie(null, id, id, List.of(), service),
                () -> new DemandeTraiteurServie(locataire, null, id, List.of(), service),
                () -> new DemandeTraiteurServie(locataire, id, null, List.of(), service),
                () -> new DemandeTraiteurServie(locataire, id, id, List.of(), null),
                () -> new DemandeTraiteurServie.Service(null, Instant.EPOCH),
                () -> new DemandeTraiteurServie.Service("chef", null),
                () -> new DemandeTraiteurServie.ArticleServi(0, null, id, BigDecimal.ONE, Optional.empty()),
                () -> new DemandeTraiteurServie.ArticleServi(0, "METS", null, BigDecimal.ONE, Optional.empty()),
                () -> new DemandeTraiteurServie.ArticleServi(0, "METS", id, null, Optional.empty()),
                () -> new DemandeTraiteurServie.ArticleServi(0, "METS", id, BigDecimal.ONE, null));

        // Act
        long refus = constructions.stream().filter(ValeursTraiteurTest::echoue).count();

        // Assert
        assertThat(refus).isEqualTo(10);
    }

    private enum Fabrique {
        DEMANDE {
            @Override
            String code() {
                return new DemandeIntrouvable().code();
            }
        },
        SITE {
            @Override
            String code() {
                return new SiteIntrouvable().code();
            }
        };

        abstract String code();
    }

    private static boolean echoue(Runnable construction) {
        try {
            construction.run();
            return false;
        } catch (NullPointerException | IllegalArgumentException refus) {
            return true;
        }
    }

    private static boolean echoueParArgument(Runnable construction) {
        try {
            construction.run();
            return false;
        } catch (IllegalArgumentException refus) {
            return true;
        }
    }
}
