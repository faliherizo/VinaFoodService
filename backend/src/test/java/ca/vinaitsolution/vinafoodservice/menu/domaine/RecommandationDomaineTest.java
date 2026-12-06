package ca.vinaitsolution.vinafoodservice.menu.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.DecisionRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PropositionPerimee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.RecommandationTropVaste;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueIngredientsCommuns;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueMetsApprecies;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueNonRedondance;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueReemploiSurplus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.AdmissionRegles;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.ControleCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreRecommandations;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreStrategies;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CaracteristiquesMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ContexteRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DecisionProposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DecisionRecommandationId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.DureeCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.MenusCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PopularitesCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RapportControle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Recommandations;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleAppliquee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDate;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ResultatRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.RecommandationFabrique;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Valeurs, registre, admission et décision des recommandations (VF-19, ADR 0143). */
class RecommandationDomaineTest {

    private static final TypeRepasId DINER = CompositionFabrique.typeRepas();
    private static final CodeRecommandation CODE = PolitiqueIngredientsCommuns.CODE;

    @ParameterizedTest
    @ValueSource(strings = {" ", "un-code-de-strategie-beaucoup-trop-long-pour-etre-retenu"})
    void doitRefuserUnCodeDeStrategieBlancOuTropLong(String code) {
        // Act & Assert
        assertThatThrownBy(() -> new CodeRecommandation(code)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitRefuserUnCodeDeStrategieAbsent() {
        // Act & Assert
        assertThatThrownBy(() -> new CodeRecommandation(null)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitOrdonnerLesCodesParOrdreAlphabetique() {
        // Act
        int ordre = new CodeRecommandation("a").compareTo(new CodeRecommandation("b"));

        // Assert
        assertThat(ordre).isNegative();
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 29})
    void doitRefuserUnHorizonHorsDeSesBornes(int jours) {
        // Act & Assert
        assertThatThrownBy(() -> new Horizon(RecommandationFabrique.DEBUT, jours)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitFinirLHorizonAuDernierDeSesJours() {
        // Act
        LocalDate au = new Horizon(RecommandationFabrique.DEBUT, 14).au();

        // Assert
        assertThat(au).isEqualTo(RecommandationFabrique.DEBUT.plusDays(13));
    }

    @Test
    void doitDaterLesRepasDeLHorizonSansRienAvantLePremierJourDuCycle() {
        // Arrange
        RepasDuCycle jour1 = new RepasDuCycle(1, DINER);
        MenusCycle menus = CompositionFabrique.menus(2, Map.of(jour1, List.of(CompositionFabrique.recette())));
        Horizon horizon = new Horizon(RecommandationFabrique.DEBUT.minusDays(1), 4);

        // Act
        List<RepasDate> repas = horizon.repas(menus, RecommandationFabrique.DEBUT);

        // Assert
        assertThat(repas).containsExactly(new RepasDate(RecommandationFabrique.DEBUT, jour1),
                new RepasDate(RecommandationFabrique.DEBUT.plusDays(2), jour1));
    }

    @Test
    void doitCompterLesJoursDEvenementDeLHorizon() {
        // Arrange
        MenusCycle menus = new MenusCycle(new DureeCycle(7), Set.of(2), new TreeMap<>());

        // Act
        long evenements = new Horizon(RecommandationFabrique.DEBUT, 14).evenements(menus, RecommandationFabrique.DEBUT);

        // Assert
        assertThat(evenements).isEqualTo(2);
    }

    @Test
    void doitEcarterLesRepasDesJoursDEvenementDuContexte() {
        // Arrange
        RepasDuCycle ordinaire = new RepasDuCycle(1, DINER);
        RepasDuCycle thematique = new RepasDuCycle(2, DINER);
        MenusCycle menus = new MenusCycle(new DureeCycle(7), Set.of(2), new TreeMap<>(Map.of(ordinaire,
                List.of(CompositionFabrique.recette()), thematique, List.of(CompositionFabrique.recette()))));
        ContexteRecommandation contexte = RecommandationFabrique.contexte(menus).horizon(RecommandationFabrique.DEBUT, 2).construire();

        // Act
        List<RepasDate> repas = contexte.repasOrdinaires();

        // Assert
        assertThat(repas).extracting(RepasDate::repas).containsExactly(ordinaire);
    }

    @Test
    void doitNeConnaitreAucunTypePourUnMetsInconnu() {
        // Arrange
        ContexteRecommandation contexte = RecommandationFabrique.contexte(CompositionFabrique.menus(7, Map.of())).construire();

        // Act
        Optional<TypePlatId> type = contexte.type(CompositionFabrique.recette());

        // Assert
        assertThat(type).isEmpty();
    }

    @Test
    void doitDireSiUnMetsConnuEstDuType() {
        // Arrange
        TypePlatId type = CompositionFabrique.typePlat();

        // Act
        boolean memeType = RecommandationFabrique.mets(CompositionFabrique.recette(), type).estDuType(type);

        // Assert
        assertThat(memeType).isTrue();
    }

    @Test
    void doitDaterLaCleDUnReemploiSeulement() {
        // Arrange
        Proposition reemploi = proposition(Optional.of(CompositionFabrique.recette()), Optional.of(UUID.randomUUID()));

        // Act
        String cle = reemploi.cle();

        // Assert
        assertThat(cle).endsWith("|" + RecommandationFabrique.DEBUT);
    }

    @Test
    void doitTerminerLaCleDUnRemplacementSansDateNiSurplus() {
        // Arrange
        Proposition ajout = proposition(Optional.empty(), Optional.empty());

        // Act
        String cle = ajout.cle();

        // Assert
        assertThat(cle).startsWith(CODE.valeur() + "|1|").endsWith("|-|-");
    }

    @Test
    void doitRemplacerLeMetsASonRang() {
        // Arrange
        RecetteId premier = CompositionFabrique.recette();
        RecetteId second = CompositionFabrique.recette();
        Proposition proposition = proposition(Optional.of(premier), Optional.empty());

        // Act
        List<RecetteId> choix = proposition.appliquer(List.of(premier, second)).mets();

        // Assert
        assertThat(choix).containsExactly(proposition.propose(), second);
    }

    @Test
    void doitAjouterLeMetsProposeQuandLeMetsRemplaceNEstPlusServi() {
        // Arrange
        RecetteId servi = CompositionFabrique.recette();
        Proposition proposition = proposition(Optional.of(CompositionFabrique.recette()), Optional.empty());

        // Act
        List<RecetteId> choix = proposition.appliquer(List.of(servi)).mets();

        // Assert
        assertThat(choix).containsExactly(servi, proposition.propose());
    }

    @Test
    void doitNePasDoublerUnMetsAjouteDejaServi() {
        // Arrange
        Proposition ajout = proposition(Optional.empty(), Optional.empty());

        // Act
        List<RecetteId> choix = ajout.appliquer(List.of(ajout.propose())).mets();

        // Assert
        assertThat(choix).containsExactly(ajout.propose());
    }

    @Test
    void doitAppliquerLaPropositionAuxMenusDuCycle() {
        // Arrange
        RecetteId servi = CompositionFabrique.recette();
        Proposition proposition = proposition(Optional.of(servi), Optional.empty());
        MenusCycle menus = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(1, DINER), List.of(servi)));

        // Act
        MenusCycle apres = proposition.appliquer(menus);

        // Assert
        assertThat(apres.choix(new RepasDuCycle(1, DINER))).containsExactly(proposition.propose());
    }

    @Test
    void doitCompleterLesFacteursDUneProposition() {
        // Arrange
        Proposition proposition = proposition(Optional.empty(), Optional.empty());

        // Act
        Proposition completee = proposition.avec(List.of(new Facteur("coutPropose", "2.95")));

        // Assert
        assertThat(completee.facteurs()).extracting(Facteur::code).containsExactly("reglesRespectees", "coutPropose");
    }

    @Test
    void doitGarderLesVingtMeilleursGainsDAbord() {
        // Arrange
        List<Proposition> propositions = new ArrayList<>();
        IntStream.rangeClosed(1, 25).forEach(gain -> propositions.add(new Proposition(CODE, repas(), Optional.empty(),
                CompositionFabrique.recette(), Optional.empty(), BigDecimal.valueOf(gain), List.of())));

        // Act
        List<Proposition> meilleures = Recommandations.meilleures(propositions);

        // Assert
        assertThat(meilleures).hasSize(Recommandations.PROPOSITIONS_MAX).first().extracting(Proposition::gain)
                .isEqualTo(BigDecimal.valueOf(25));
    }

    @Test
    void doitEcarterLesPropositionsDejaDecidees() {
        // Arrange
        Proposition decidee = proposition(Optional.empty(), Optional.empty());
        Proposition ouverte = proposition(Optional.empty(), Optional.empty());
        Recommandations recommandations = new Recommandations(List.of(decidee, ouverte), List.of(), List.of());

        // Act
        Recommandations restantes = recommandations.sauf(Set.of(decidee.cle()));

        // Assert
        assertThat(restantes.propositions()).containsExactly(ouverte);
    }

    @Test
    void doitRefuserUnRefusSansMotif() {
        // Act & Assert
        assertThatThrownBy(() -> new DecisionRecommandation.Verdict(DecisionProposition.REFUSEE, Optional.empty(),
                new Acte(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT))).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitModifierLeCycleSeulementPourUneAcceptationNonDatee() {
        // Arrange
        Proposition remplacement = proposition(Optional.of(CompositionFabrique.recette()), Optional.empty());

        // Act
        boolean modifie = decision(remplacement, DecisionProposition.ACCEPTEE).modifieLeCycle();

        // Assert
        assertThat(modifie).isTrue();
    }

    @Test
    void doitNePasModifierLeCyclePourUnReemploiDate() {
        // Arrange
        Proposition reemploi = proposition(Optional.of(CompositionFabrique.recette()), Optional.of(UUID.randomUUID()));

        // Act
        boolean modifie = decision(reemploi, DecisionProposition.ACCEPTEE).modifieLeCycle();

        // Assert
        assertThat(modifie).isFalse();
    }

    @Test
    void doitNePasModifierLeCyclePourUnRefus() {
        // Arrange
        Proposition remplacement = proposition(Optional.of(CompositionFabrique.recette()), Optional.empty());

        // Act
        boolean modifie = decision(remplacement, DecisionProposition.REFUSEE).modifieLeCycle();

        // Assert
        assertThat(modifie).isFalse();
    }

    @Test
    void doitRefuserUneStrategieDeclareeDeuxFois() {
        // Act & Assert
        assertThatThrownBy(() -> new RegistreRecommandations(List.of(new PolitiqueReemploiSurplus(), new PolitiqueReemploiSurplus())))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void doitRefuserUneStrategieQueLeLogicielNOffrePas() {
        // Arrange
        RegistreRecommandations registre = new RegistreRecommandations(List.of(new PolitiqueReemploiSurplus()));

        // Act & Assert
        assertThatThrownBy(() -> registre.exiger(PolitiqueIngredientsCommuns.CODE)).isInstanceOf(ValidationEchouee.class);
    }

    @Test
    void doitOffrirLesStrategiesParCode() {
        // Arrange
        RegistreRecommandations registre = new RegistreRecommandations(List.of(new PolitiqueReemploiSurplus(),
                new PolitiqueMetsApprecies(), new PolitiqueIngredientsCommuns()));

        // Act
        List<CodeRecommandation> codes = registre.codes();

        // Assert
        assertThat(codes).containsExactly(PolitiqueIngredientsCommuns.CODE, PolitiqueMetsApprecies.CODE, PolitiqueReemploiSurplus.CODE);
    }

    @Test
    void doitRendreLaStrategieOfferteDeCeCode() {
        // Arrange
        PolitiqueReemploiSurplus reemploi = new PolitiqueReemploiSurplus();
        RegistreRecommandations registre = new RegistreRecommandations(List.of(reemploi));

        // Act
        PolitiqueRecommandation politique = registre.exiger(PolitiqueReemploiSurplus.CODE);

        // Assert
        assertThat(politique).isSameAs(reemploi);
    }

    @Test
    void doitNommerLesRefusDesRecommandationsParLeurCode() {
        // Act
        List<String> codes = List.of(new PropositionPerimee().code(), new RecommandationTropVaste().code());

        // Assert
        assertThat(codes).containsExactly(PropositionPerimee.CODE, RecommandationTropVaste.CODE);
    }

    @Test
    void doitNeCompterAucunEvenementAvantLePremierJourDuCycle() {
        // Arrange
        MenusCycle menus = new MenusCycle(new DureeCycle(7), Set.of(1), new TreeMap<>());

        // Act
        long evenements = new Horizon(RecommandationFabrique.DEBUT.minusDays(3), 3).evenements(menus, RecommandationFabrique.DEBUT);

        // Assert
        assertThat(evenements).isZero();
    }

    @Test
    void doitToutAdmettreSansRegleActive() {
        // Arrange
        AdmissionRegles admission = new AdmissionRegles(controle(), List.of(), Map.of(),
                new AdmissionRegles.Etat(CompositionFabrique.menus(7, Map.of()), PopularitesCycle.AUCUNE));

        // Act
        boolean admis = admission.admet(CompositionFabrique.menus(7, Map.of()));

        // Assert
        assertThat(admis).isTrue();
    }

    @Test
    void doitRefuserUnChangementQuiAjouteUneViolationBloquante() {
        // Arrange
        Volaille volaille = volaille();
        MenusCycle apres = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(1, DINER), List.of(volaille.premier(), volaille.second())));

        // Act
        boolean admis = volaille.admission().admet(apres);

        // Assert
        assertThat(admis).isFalse();
    }

    @Test
    void doitAdmettreUnChangementSansNouvelleViolation() {
        // Arrange
        Volaille volaille = volaille();
        MenusCycle apres = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(1, DINER), List.of(volaille.second())));

        // Act
        boolean admis = volaille.admission().admet(apres);

        // Assert
        assertThat(admis).isTrue();
    }

    @Test
    void doitCompterLesReglesBloquantesActivesSeulement() {
        // Arrange
        RegleAppliquee avertissement = CompositionFabrique.regle("non-redondance", CompositionFabrique.familles(Set.of()),
                Severite.AVERTISSEMENT);
        RegleAppliquee bloquante = CompositionFabrique.regle("non-redondance", CompositionFabrique.familles(Set.of()), Severite.BLOQUANTE);
        AdmissionRegles admission = new AdmissionRegles(controle(), List.of(avertissement, bloquante), Map.of(),
                new AdmissionRegles.Etat(CompositionFabrique.menus(7, Map.of()), PopularitesCycle.AUCUNE));

        // Act
        long bloquantes = admission.reglesBloquantes();

        // Assert
        assertThat(bloquantes).isEqualTo(1);
    }

    @Test
    void doitCompterPourUneViolationUneRegleBloquanteNonEvaluee() {
        // Arrange
        RegleAppliquee inconnue = CompositionFabrique.regle("strategie-retiree", CompositionFabrique.seuil(Optional.empty()),
                Severite.BLOQUANTE);

        // Act
        long bloquantes = AdmissionRegles.bloquantes(new RapportControle(List.of(ResultatRegle.indisponible(inconnue))));

        // Assert
        assertThat(bloquantes).isEqualTo(1);
    }

    /** Deux mets de la volaille, une règle bloquante de non-redondance, et un cycle qui sert le premier seul. */
    private record Volaille(RecetteId premier, RecetteId second, AdmissionRegles admission) {
    }

    private static Volaille volaille() {
        FamilleId famille = CompositionFabrique.famille();
        RecetteId premier = CompositionFabrique.recette();
        RecetteId second = CompositionFabrique.recette();
        Map<RecetteId, CaracteristiquesMets> caracteristiques = Map.of(premier, CompositionFabrique.mets(Optional.empty(), Set.of(famille)),
                second, CompositionFabrique.mets(Optional.empty(), Set.of(famille)));
        RegleAppliquee regle = CompositionFabrique.regle("non-redondance", CompositionFabrique.familles(Set.of(famille)), Severite.BLOQUANTE);
        MenusCycle avant = CompositionFabrique.menus(7, Map.of(new RepasDuCycle(1, DINER), List.of(premier)));
        return new Volaille(premier, second, new AdmissionRegles(controle(), List.of(regle), caracteristiques,
                new AdmissionRegles.Etat(avant, PopularitesCycle.AUCUNE)));
    }

    private static ControleCycle controle() {
        return new ControleCycle(new RegistreStrategies(List.of(new PolitiqueNonRedondance())));
    }

    private static RepasDate repas() {
        return new RepasDate(RecommandationFabrique.DEBUT, new RepasDuCycle(1, DINER));
    }

    private static Proposition proposition(Optional<RecetteId> remplace, Optional<UUID> surplus) {
        return new Proposition(CODE, repas(), remplace, CompositionFabrique.recette(), surplus, BigDecimal.ONE,
                List.of(new Facteur("reglesRespectees", "true")));
    }

    private static DecisionRecommandation decision(Proposition proposition, DecisionProposition decision) {
        return new DecisionRecommandation(new DecisionRecommandationId(UUID.randomUUID()), new LocataireId(UUID.randomUUID()),
                new CycleId(UUID.randomUUID()), proposition, new DecisionRecommandation.NomsMets(Optional.empty(), "Mets"),
                new DecisionRecommandation.Verdict(decision, Optional.of(new Motif("Déjà servi la semaine passée")),
                        new Acte(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT)), 1);
    }
}
