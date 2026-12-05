package ca.vinaitsolution.vinafoodservice.menu.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.BottinMetsTropVaste;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ParametrageHorsPortee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleNonConforme;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleVide;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.MetsIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PlafondReglesAtteint;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.RegleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ValidationParLAuteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Accord;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.BornesSeuil;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CaracteristiquesMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ChoixRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CoutMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamillesDuMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.IntervalleMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ModificationMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MontantPrevu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Parametre;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RapportControle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ResultatRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Validation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Violation;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/** Valeurs de la composition des menus (VF-08) : choix, règles, contrôle, coût et validation. */
class ValeursCompositionTest {

    private final TypeRepasId diner = new TypeRepasId(UUID.fromString("00000000-0000-0000-0000-000000000001"));
    private final TypeRepasId souper = new TypeRepasId(UUID.fromString("00000000-0000-0000-0000-000000000002"));

    @Test
    void doitGarderLesChoixDansLOrdreServi() {
        // Arrange
        RecetteId premier = CompositionFabrique.recette();
        RecetteId second = CompositionFabrique.recette();

        // Act
        ChoixRepas choix = new ChoixRepas(List.of(second, premier));

        // Assert
        assertThat(choix.mets()).containsExactly(second, premier);
    }

    @Test
    void doitEffacerLeRepasAvecUnChoixVide() {
        // Act
        ChoixRepas choix = new ChoixRepas(List.of());

        // Assert
        assertThat(choix.estVide()).isTrue();
    }

    @Test
    void doitRefuserPlusDeHuitChoix() {
        // Arrange
        List<RecetteId> neuf = IntStream.range(0, 9).mapToObj(rang -> CompositionFabrique.recette()).toList();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ChoixRepas(neuf))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("choix", "menu.repas.choix-trop-nombreux"));
    }

    @Test
    void doitRefuserUnMetsOffertDeuxFoisAuMemeRepas() {
        // Arrange
        RecetteId mets = CompositionFabrique.recette();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ChoixRepas(List.of(mets, mets)))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("choix", "menu.repas.choix-en-double"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "   ")
    void doitIgnorerUnMotifAbsentOuBlanc(String texte) {
        // Act
        Optional<Motif> motif = Motif.facultatif(Optional.ofNullable(texte));

        // Assert
        assertThat(motif).isEmpty();
    }

    @Test
    void doitRetirerLesEspacesDuMotif() {
        // Act
        Optional<Motif> motif = Motif.facultatif(Optional.of("  Livraison de poisson annulée "));

        // Assert
        assertThat(motif).contains(new Motif("Livraison de poisson annulée"));
    }

    @Test
    void doitRefuserUnMotifTropLong() {
        // Arrange
        Optional<String> texte = Optional.of("m".repeat(501));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> Motif.facultatif(texte))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("motif", "menu.repas.motif-invalide"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "  ")
    void doitRefuserUnMotifVide(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Motif(texte));
    }

    @Test
    void doitRetirerLesEspacesDuCommentaire() {
        // Act
        Commentaire commentaire = new Commentaire("  Trop de friture le jour 3 ");

        // Assert
        assertThat(commentaire.valeur()).isEqualTo("Trop de friture le jour 3");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void doitRefuserUnCommentaireVide(String texte) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Commentaire(texte))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("commentaire", "menu.cycle.commentaire-invalide"));
    }

    @Test
    void doitRefuserUnCommentaireTropLong() {
        // Arrange
        String texte = "c".repeat(2_001);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Commentaire(texte));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = " ")
    void doitRefuserUnCodeDeStrategieVide(String code) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeStrategie(code))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("strategie", "menu.regle.strategie-inconnue"));
    }

    @Test
    void doitRefuserUnCodeDeStrategieTropLong() {
        // Arrange
        String code = "s".repeat(41);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new CodeStrategie(code));
    }

    @Test
    void doitOrdonnerLesCodesDeStrategie() {
        // Act
        int ordre = new CodeStrategie("harmonie").compareTo(new CodeStrategie("repetition"));

        // Assert
        assertThat(ordre).isNegative();
    }

    @Test
    void doitRefuserUnAccordDUneFamilleAvecElleMeme() {
        // Arrange
        FamilleId famille = CompositionFabrique.famille();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Accord(famille, famille))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("parametres.accords", "menu.regle.accord-invalide"));
    }

    @ParameterizedTest
    @CsvSource({"0, false", "1, true", "8, true", "9, false"})
    void doitBornerLeSeuil(int seuil, boolean contenu) {
        // Arrange
        BornesSeuil bornes = new BornesSeuil(1, 8);

        // Act
        boolean contient = bornes.contient(seuil);

        // Assert
        assertThat(contient).isEqualTo(contenu);
    }

    @Test
    void doitRefuserDesBornesInversees() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new BornesSeuil(9, 1));
    }

    @Test
    void doitRefuserPlusDeCinqFamillesParMets() {
        // Arrange
        Set<FamilleId> six = Set.of(CompositionFabrique.famille(), CompositionFabrique.famille(), CompositionFabrique.famille(),
                CompositionFabrique.famille(), CompositionFabrique.famille(), CompositionFabrique.famille());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new FamillesDuMets(six))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("familles", "menu.mets.familles-trop-nombreuses"));
    }

    @Test
    void doitSavoirSiUnMetsEstDUneFamille() {
        // Arrange
        FamilleId poulet = CompositionFabrique.famille();
        FamillesDuMets familles = new FamillesDuMets(Set.of(poulet));

        // Act
        boolean contient = familles.contient(poulet);

        // Assert
        assertThat(contient).isTrue();
    }

    @ParameterizedTest
    @CsvSource({"PLUS_CHER, true, true", "NEUTRE, false, true", "MOINS_CHER, false, true"})
    void doitClasserUnMetsSelonSonIntervalle(IntervalleMets intervalle, boolean plusCher, boolean classe) {
        // Act
        CaracteristiquesMets mets = CompositionFabrique.metsDansIntervalle(intervalle);

        // Assert
        assertThat(List.of(mets.estPlusCher(), mets.estClasse())).containsExactly(plusCher, classe);
    }

    @Test
    void doitNeRienSavoirDUnMetsInconnu() {
        // Act
        CaracteristiquesMets mets = CaracteristiquesMets.INCONNU;

        // Assert
        assertThat(List.of(mets.estPlusCher(), mets.estClasse(), mets.typePlat().isPresent())).containsOnly(false);
    }

    @ParameterizedTest
    @EnumSource(IntervalleMets.class)
    void doitLireUnIntervallePublie(IntervalleMets intervalle) {
        // Act
        Optional<IntervalleMets> lu = IntervalleMets.deNom(intervalle.name());

        // Assert
        assertThat(lu).contains(intervalle);
    }

    @Test
    void doitIgnorerUnIntervalleInconnu() {
        // Act
        Optional<IntervalleMets> lu = IntervalleMets.deNom("HORS_BORNES");

        // Assert
        assertThat(lu).isEmpty();
    }

    @Test
    void doitRefuserUnCoutNegatif() {
        // Arrange
        BigDecimal negatif = new BigDecimal("-0.01");

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new CoutMets(negatif, false));
    }

    @ParameterizedTest
    @CsvSource({"false, false, false", "true, false, true", "false, true, true", "true, true, true"})
    void doitRendreUneSommePartielleSiUnTermeLEst(boolean premier, boolean second, boolean partiel) {
        // Arrange
        MontantPrevu gauche = new MontantPrevu(new BigDecimal("1.10"), premier);

        // Act
        MontantPrevu somme = gauche.plus(new MontantPrevu(new BigDecimal("2.205"), second));

        // Assert
        assertThat(somme).isEqualTo(new MontantPrevu(new BigDecimal("3.305"), partiel));
    }

    @Test
    void doitArrondirAuCentUneSeuleFois() {
        // Arrange
        MontantPrevu montant = new MontantPrevu(new BigDecimal("4.125"), false);

        // Act
        BigDecimal arrondi = montant.arrondi();

        // Assert
        assertThat(arrondi).isEqualTo(new BigDecimal("4.13"));
    }

    @Test
    void doitIgnorerLesRepasVidesDesMenus() {
        // Arrange
        RepasDuCycle vide = new RepasDuCycle(1, diner);

        // Act
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(vide, List.of()));

        // Assert
        assertThat(List.of(menus.repas().isEmpty(), menus.choix(vide).isEmpty(), menus.mets().isEmpty())).containsOnly(true);
    }

    @Test
    void doitListerLesMetsServisDuCycle() {
        // Arrange
        RecetteId soupe = CompositionFabrique.recette();
        RecetteId poulet = CompositionFabrique.recette();
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(1, diner), List.of(soupe, poulet),
                new RepasDuCycle(2, souper), List.of(poulet)));

        // Act
        Set<RecetteId> mets = menus.mets();

        // Assert
        assertThat(mets).containsExactlyInAnyOrder(soupe, poulet);
    }

    @Test
    void doitConnaitreSesJourneesDException() {
        // Arrange
        MenusCycle menus = new MenusCycle(new DureeCycle(7), Set.of(3), new java.util.TreeMap<>());

        // Act
        List<Boolean> exceptions = List.of(menus.estException(3), menus.estException(4));

        // Assert
        assertThat(exceptions).containsExactly(true, false);
    }

    @ParameterizedTest
    @CsvSource({"1, 14, 1", "13, 2, 3", "2, 5, 3", "5, 5, 0"})
    void doitMesurerLEcartEnRecommencantLeCycle(int premier, int second, int ecart) {
        // Arrange
        MenusCycle menus = CompositionFabrique.menus(14, Map.of());

        // Act
        int mesure = menus.ecart(premier, second);

        // Assert
        assertThat(mesure).isEqualTo(ecart);
    }

    @Test
    void doitOrdonnerLesRepasParJourPuisParType() {
        // Arrange
        List<RepasDuCycle> repas = new java.util.ArrayList<>(List.of(new RepasDuCycle(2, diner), new RepasDuCycle(1, souper),
                new RepasDuCycle(1, diner)));

        // Act
        Collections.sort(repas);

        // Assert
        assertThat(repas).containsExactly(new RepasDuCycle(1, diner), new RepasDuCycle(1, souper), new RepasDuCycle(2, diner));
    }

    @Test
    void doitTracerQuiAModifieUnRepasEtQuand() {
        // Arrange
        ModificationMenu trace = new ModificationMenu(new RepasDuCycle(1, diner),
                new ModificationMenu.Changement(List.of(), List.of(CompositionFabrique.recette())), Optional.empty(),
                new Validation.Evenement(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT));

        // Act
        List<Object> auteur = List.of(trace.par(), trace.le());

        // Assert
        assertThat(auteur).containsExactly(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT);
    }

    @ParameterizedTest
    @EnumSource(Parametre.class)
    void doitNeRenseignerQueLesParametresSaisis(Parametre parametre) {
        // Arrange
        ParametresRegle vides = new ParametresRegle(Set.of(), List.of(), Optional.empty(), Set.of(), Set.of());

        // Act
        boolean renseigne = vides.renseigne(parametre);

        // Assert
        assertThat(renseigne).isFalse();
    }

    @ParameterizedTest
    @EnumSource(Parametre.class)
    void doitRenseignerChaqueParametreSaisi(Parametre parametre) {
        // Arrange
        ParametresRegle complets = complets();

        // Act
        boolean renseigne = complets.renseigne(parametre);

        // Assert
        assertThat(renseigne).isTrue();
    }

    @Test
    void doitNeGarderQueLesParametresAdmis() {
        // Arrange
        ParametresRegle complets = complets();

        // Act
        ParametresRegle restreints = complets.restreintsA(EnumSet.of(Parametre.SEUIL, Parametre.TYPES_REPAS));

        // Assert
        assertThat(restreints).isEqualTo(new ParametresRegle(Set.of(), List.of(), complets.seuil(), complets.typesRepas(), Set.of()));
    }

    @Test
    void doitEcarterLesTypesDeRepasDUneStrategieQuiNeLesAdmetPas() {
        // Arrange
        ParametresRegle complets = complets();

        // Act
        ParametresRegle restreints = complets.restreintsA(EnumSet.of(Parametre.FAMILLES));

        // Assert
        assertThat(restreints).isEqualTo(new ParametresRegle(complets.familles(), List.of(), Optional.empty(), Set.of(), Set.of()));
    }

    @Test
    void doitGarderTousLesParametresAdmis() {
        // Arrange
        ParametresRegle complets = complets();

        // Act
        ParametresRegle restreints = complets.restreintsA(EnumSet.allOf(Parametre.class));

        // Assert
        assertThat(restreints).isEqualTo(complets);
    }

    @Test
    void doitViserTousLesTypesDeRepasSansEnDeclarer() {
        // Arrange
        ParametresRegle parametres = CompositionFabrique.seuil(Optional.of(2));

        // Act
        boolean vise = parametres.vise(souper);

        // Assert
        assertThat(vise).isTrue();
    }

    @ParameterizedTest
    @CsvSource({"00000000-0000-0000-0000-000000000001, true", "00000000-0000-0000-0000-000000000002, false"})
    void doitNeViserQueLesTypesDeRepasDeclares(UUID type, boolean attendu) {
        // Arrange
        ParametresRegle parametres = CompositionFabrique.couverture(Set.of(diner), Set.of(CompositionFabrique.typePlat()));

        // Act
        boolean vise = parametres.vise(new TypeRepasId(type));

        // Assert
        assertThat(vise).isEqualTo(attendu);
    }

    @Test
    void doitRefuserPlusDeCinquanteValeursParParametre() {
        // Arrange
        Set<FamilleId> familles = IntStream.range(0, 51).mapToObj(rang -> CompositionFabrique.famille())
                .collect(java.util.stream.Collectors.toSet());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> CompositionFabrique.familles(familles))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("parametres.familles", "menu.regle.parametres-trop-nombreux"));
    }

    @ParameterizedTest
    @CsvSource({"BLOQUANTE, true, false", "AVERTISSEMENT, true, true", "BLOQUANTE, false, true"})
    void doitNeBloquerQueSurUneRegleBloquanteViolee(Severite severite, boolean violee, boolean soumissible) {
        // Arrange
        List<Violation> violations = violee ? List.of(new Violation(new RepasDuCycle(1, diner), List.of(),
                List.of(new Facteur("famille", "poulet")))) : List.of();
        ResultatRegle resultat = new ResultatRegle(CompositionFabrique.regle("non-redondance",
                CompositionFabrique.seuil(Optional.empty()), severite), violations);

        // Act
        RapportControle rapport = new RapportControle(List.of(resultat));

        // Assert
        assertThat(List.of(rapport.estBloquant(), resultat.estConforme())).containsExactly(!soumissible, !violee);
    }

    @Test
    void doitOublierLaDecisionPrecedenteALaSoumission() {
        // Arrange
        Validation decidee = Validation.soumise(CompositionFabrique.CHEF, Instant.EPOCH)
                .decidee(CompositionFabrique.CONTRATS, Instant.EPOCH, Optional.of(new Commentaire("À revoir")));

        // Act
        Validation soumise = Validation.soumise(new Acteur("autre-chef"), CompositionFabrique.MAINTENANT);

        // Assert
        assertThat(List.of(soumise.decision(), soumise.commentaire(), decidee.decision().isPresent()))
                .containsExactly(Optional.empty(), Optional.empty(), true);
    }

    @ParameterizedTest
    @CsvSource({"chef-de-production, true", "gestion-de-contrats, false"})
    void doitSavoirQuiASoumis(String sujet, boolean attendu) {
        // Arrange
        Validation soumise = Validation.soumise(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT);

        // Act
        boolean parLui = soumise.estSoumisePar(new Acteur(sujet));

        // Assert
        assertThat(parLui).isEqualTo(attendu);
    }

    @Test
    void doitNeRienAttribuerAUnCycleJamaisSoumis() {
        // Act
        boolean parLui = Validation.AUCUNE.estSoumisePar(CompositionFabrique.CHEF);

        // Assert
        assertThat(parLui).isFalse();
    }

    @ParameterizedTest
    @CsvSource({"BROUILLON, true, false", "EN_VALIDATION, false, true", "APPROUVE, false, false", "RETOURNE, true, false"})
    void doitNAdmettreQueLesTransitionsDeLaMachineDEtats(EtatCycle etat, boolean seSoumet, boolean seDecide) {
        // Act
        List<Boolean> transitions = List.of(etat.seSoumet(), etat.seDecide());

        // Assert
        assertThat(transitions).containsExactly(seSoumet, seDecide);
    }

    @Test
    void doitNommerSesPermissionsEtSesErreurs() {
        // Act
        List<String> codes = List.of(PermissionMenu.VALIDER.code(), PermissionMenu.CONFIGURER.code(), Parametre.SEUIL.champ(),
                new BottinMetsTropVaste().code(), new ParametrageHorsPortee().code(), new CycleNonConforme().code(),
                new CycleVide().code(), new MetsIntrouvable().code(), new PlafondReglesAtteint().code(), new RegleIntrouvable().code(),
                new TransitionInvalide().code(), new ValidationParLAuteur().code());

        // Assert
        assertThat(codes).containsExactly("menu.valider", "menu.configurer", "parametres.seuil", "menu.mets.bottin-trop-vaste",
                "menu.configuration.hors-portee", "menu.cycle.non-conforme", "menu.cycle.vide", "menu.mets.introuvable",
                "menu.regle.plafond-atteint", "menu.regle.introuvable", "menu.cycle.transition-invalide",
                "menu.cycle.validation-par-l-auteur");
    }

    private ParametresRegle complets() {
        return new ParametresRegle(Set.of(CompositionFabrique.famille()),
                List.of(new Accord(CompositionFabrique.famille(), CompositionFabrique.famille())), Optional.of(3), Set.of(diner),
                Set.of(CompositionFabrique.typePlat()));
    }
}
