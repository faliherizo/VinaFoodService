package ca.vinaitsolution.vinafoodservice.menu.domaine;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.RegleComposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ChoixRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Lignee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ModificationMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RapportControle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleAppliquee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleFigee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ReglesFigees;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Retour;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeSiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Validation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.VariantesRepas;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.MenuFabrique;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

/**
 * Nouvelle version d'un cycle approuvé, retour commenté par cellule, motif exigé hors recommandation, règles figées à l'approbation et
 * portée d'une règle par type de site (VF-90, ADR 0205).
 */
class VersionsEtRetoursTest {

    private static final RapportControle CONFORME = new RapportControle(List.of());
    private static final Acte CREATION = new Acte(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT);

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final TypeRepasId diner = CompositionFabrique.typeRepas();
    private final RepasDuCycle premierDiner = new RepasDuCycle(1, diner);
    private final RecetteId soupe = CompositionFabrique.recette();
    private final RecetteId poulet = CompositionFabrique.recette();
    private final RecetteId tofu = CompositionFabrique.recette();
    private final TypeSiteId camp = new TypeSiteId(UUID.randomUUID());

    @Test
    void doitCreerUneNouvelleVersionEnBrouillonQuiRepriseLaComposition() {
        // Arrange
        CycleMenus approuve = approuve();
        CycleId nouvelle = new CycleId(UUID.randomUUID());

        // Act
        CycleMenus version = approuve.nouvelleVersion(nouvelle, CREATION);

        // Assert
        assertThat(List.of(version.id(), version.etat(), version.repas(), version.revision().version(), version.validation()))
                .containsExactly(nouvelle, EtatCycle.BROUILLON, approuve.repas(), new VersionAgregat(0), Validation.AUCUNE);
        assertThat(version.lignee()).isEqualTo(new Lignee(2, Optional.of(new Lignee.Derivation(approuve.id(), CREATION))));
        assertThat(List.of(version.site(), version.planification().nom(), version.recommandes(premierDiner)))
                .containsExactly(approuve.site(), approuve.planification().nom(), Set.of(poulet));
        assertThat(approuve.etat()).isEqualTo(EtatCycle.APPROUVE);
    }

    @ParameterizedTest
    @EnumSource(value = EtatCycle.class, names = "APPROUVE", mode = EnumSource.Mode.EXCLUDE)
    void doitRefuserUneNouvelleVersionDUnCycleNonApprouve(EtatCycle etat) {
        // Arrange
        CycleMenus cycle = MenuFabrique.cycle(locataire, etat, Map.of());
        CycleId nouvelle = new CycleId(UUID.randomUUID());

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> cycle.nouvelleVersion(nouvelle, CREATION));
    }

    @Test
    void doitRemplacerUnCycleApprouve() {
        // Arrange
        CycleMenus approuve = approuve();

        // Act
        approuve.remplacer(CompositionFabrique.modification(4, CompositionFabrique.CONTRATS));

        // Assert
        assertThat(List.of(approuve.etat(), approuve.revision().version())).containsExactly(EtatCycle.REMPLACE, new VersionAgregat(5));
    }

    @ParameterizedTest
    @EnumSource(value = EtatCycle.class, names = "APPROUVE", mode = EnumSource.Mode.EXCLUDE)
    void doitRefuserDeRemplacerUnCycleNonApprouve(EtatCycle etat) {
        // Arrange
        CycleMenus cycle = MenuFabrique.cycle(locataire, etat, Map.of());

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class)
                .isThrownBy(() -> cycle.remplacer(CompositionFabrique.modification(0, CompositionFabrique.CONTRATS)));
    }

    @Test
    void doitFigerLesReglesALApprobation() {
        // Arrange
        CycleMenus cycle = soumis();
        ReglesFigees regles = new ReglesFigees(CompositionFabrique.MAINTENANT, List.of(new RegleFigee(regle(Optional.empty()), 3)));

        // Act
        cycle.approuver(regles, CompositionFabrique.modification(3, CompositionFabrique.CONTRATS));

        // Assert
        assertThat(cycle.validation().reglesFigees()).contains(regles);
    }

    @Test
    void doitApprouverSansRegleFigeeConnue() {
        // Arrange
        CycleMenus cycle = soumis();

        // Act
        cycle.approuver(CompositionFabrique.sansRegle(), CompositionFabrique.modification(3, CompositionFabrique.CONTRATS));

        // Assert
        assertThat(cycle.validation().reglesFigees()).get().extracting(ReglesFigees::regles)
                .asInstanceOf(InstanceOfAssertFactories.LIST).isEmpty();
    }

    @Test
    void doitRetournerAvecDesCommentairesParCellule() {
        // Arrange
        CycleMenus cycle = soumis();
        Retour retour = new Retour(Optional.empty(), Map.of(premierDiner, new Commentaire("Trop de friture")));

        // Act
        cycle.retourner(retour, CompositionFabrique.modification(3, CompositionFabrique.CONTRATS));

        // Assert
        assertThat(List.of(cycle.etat(), cycle.validation().cellules(), cycle.validation().commentaire()))
                .containsExactly(EtatCycle.RETOURNE, Map.of(premierDiner, new Commentaire("Trop de friture")), Optional.empty());
    }

    @Test
    void doitRefuserUnCommentaireDeCelluleHorsDuCycle() {
        // Arrange
        CycleMenus cycle = soumis();
        Retour retour = new Retour(Optional.empty(), Map.of(new RepasDuCycle(15, diner), new Commentaire("Hors cycle")));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> cycle.retourner(retour, CompositionFabrique.modification(3, CompositionFabrique.CONTRATS)))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("commentaires", CycleMenus.CELLULE_HORS_CYCLE));
    }

    @Test
    void doitEffacerLesCommentairesDuRetourALaSoumissionSuivante() {
        // Arrange
        Validation retournee = Validation.soumise(CompositionFabrique.CHEF, Instant.EPOCH)
                .retournee(new Acte(CompositionFabrique.CONTRATS, Instant.EPOCH), new Retour(Optional.empty(),
                        Map.of(premierDiner, new Commentaire("À revoir"))));

        // Act
        Validation soumise = Validation.soumise(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT);

        // Assert
        assertThat(List.of(soumise.cellules(), soumise.reglesFigees(), retournee.cellules().size()))
                .containsExactly(Map.of(), Optional.empty(), 1);
    }

    @Test
    void doitAccepterUneRecommandationSansMotifEtMarquerLeMetsRecommande() {
        // Arrange
        CycleMenus cycle = composeAuJour(List.of(soupe));

        // Act
        ModificationMenu trace = cycle.accepter(premierDiner, new ChoixRepas(List.of(poulet)),
                CycleMenus.Remplacement.recommandation(poulet, Optional.empty()), CompositionFabrique.modification(1, CompositionFabrique.CHEF));

        // Assert
        assertThat(List.of(cycle.recommandes(premierDiner), trace.changement().recommandesEcartes())).containsExactly(Set.of(poulet), Set.of());
    }

    @Test
    void doitExigerUnMotifPourEcarterUnMetsRecommande() {
        // Arrange
        CycleMenus cycle = recommandeAuJour();
        ChoixRepas choix = new ChoixRepas(List.of(tofu));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class)
                .isThrownBy(() -> cycle.composer(premierDiner, choix, Optional.empty(), CompositionFabrique.modification(2, CompositionFabrique.CHEF)))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("motif", CycleMenus.MOTIF_REQUIS));
    }

    @Test
    void doitTracerLeMetsRecommandeEcarteAvecSonMotif() {
        // Arrange
        CycleMenus cycle = recommandeAuJour();

        // Act
        ModificationMenu trace = cycle.composer(premierDiner, new ChoixRepas(List.of(tofu)), Optional.of(new Motif("Arrivage de tofu")),
                CompositionFabrique.modification(2, CompositionFabrique.CHEF));

        // Assert
        assertThat(List.of(trace.changement().recommandesEcartes(), trace.motif(), cycle.recommandes(premierDiner)))
                .containsExactly(Set.of(poulet), Optional.of(new Motif("Arrivage de tofu")), Set.of());
    }

    @Test
    void doitGarderLeMetsRecommandeResteAuRepasSansMotif() {
        // Arrange
        CycleMenus cycle = recommandeAuJour();

        // Act
        ModificationMenu trace = cycle.composer(premierDiner, new ChoixRepas(List.of(poulet, tofu)), Optional.empty(),
                CompositionFabrique.modification(2, CompositionFabrique.CHEF));

        // Assert
        assertThat(List.of(trace.changement().recommandesEcartes(), cycle.recommandes(premierDiner))).containsExactly(Set.of(), Set.of(poulet));
    }

    @Test
    void doitNeReconstituerQueLesMetsRecommandesRestesAuRepas() {
        // Arrange
        RepasDuCycle deuxiemeDiner = new RepasDuCycle(2, diner);
        CycleMenus.DetailsRepas details = new CycleMenus.DetailsRepas(Map.of(),
                Map.of(premierDiner, Set.of(poulet, tofu), deuxiemeDiner, Set.of(tofu)));

        // Act
        CycleMenus cycle = new CycleMenus(new CycleId(UUID.randomUUID()), locataire, MenuFabrique.planification(MenuFabrique.site(), 7,
                "2026-11-02"), new CycleMenus.Contenu(EtatCycle.BROUILLON, Map.of(), Map.of(premierDiner, List.of(poulet),
                deuxiemeDiner, List.of(soupe)), details, CycleMenus.Suivi.INITIAL));

        // Assert
        assertThat(cycle.details().recommandes()).isEqualTo(Map.of(premierDiner, Set.of(poulet)));
        assertThat(cycle.details().variantes()).isEmpty();
    }

    @Test
    void doitCreerDesDetailsDeRepasSansMetsRecommande() {
        // Act
        CycleMenus.DetailsRepas details = new CycleMenus.DetailsRepas(Map.of(premierDiner, VariantesRepas.AUCUNE));

        // Assert
        assertThat(details.recommandes()).isEmpty();
    }

    @Test
    void doitDonnerLaPremiereLigneeAUnCycleCree() {
        // Act
        CycleMenus cycle = MenuFabrique.brouillon(locataire, MenuFabrique.site(), 7, "2026-11-02");

        // Assert
        assertThat(List.of(cycle.lignee(), cycle.lignee().precedente())).containsExactly(Lignee.PREMIERE, Optional.empty());
    }

    @Test
    void doitDeriverLaLigneeSuivante() {
        // Arrange
        CycleId precedente = new CycleId(UUID.randomUUID());

        // Act
        Lignee suivante = Lignee.PREMIERE.suivante(precedente, CREATION).suivante(new CycleId(UUID.randomUUID()), CREATION);

        // Assert
        assertThat(suivante.numero()).isEqualTo(3);
    }

    @Test
    void doitNommerLaVersionPrecedente() {
        // Arrange
        CycleId precedente = new CycleId(UUID.randomUUID());

        // Act
        Optional<CycleId> lue = Lignee.PREMIERE.suivante(precedente, CREATION).precedente();

        // Assert
        assertThat(lue).contains(precedente);
    }

    @Test
    void doitRefuserUnNumeroDeVersionNul() {
        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new Lignee(0, Optional.empty()));
    }

    @Test
    void doitRefuserUnRetourSansAucunCommentaire() {
        // Arrange
        Optional<Commentaire> aucun = Optional.empty();
        Map<RepasDuCycle, Commentaire> cellules = Map.of();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Retour(aucun, cellules))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("commentaire", "menu.cycle.commentaire-invalide"));
    }

    @Test
    void doitRefuserUnRetourDePlusDeCentCellules() {
        // Arrange
        Map<RepasDuCycle, Commentaire> cellules = new HashMap<>();
        IntStream.rangeClosed(1, Retour.CELLULES_MAX + 1).forEach(jour -> cellules.put(new RepasDuCycle(jour, diner), new Commentaire("x")));
        Optional<Commentaire> aucun = Optional.empty();

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new Retour(aucun, cellules))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.LIST)
                .containsExactly(new ErreurChamp("commentaires", Retour.TROP_DE_CELLULES));
    }

    @Test
    void doitAccepterUnRetourDeCentCellules() {
        // Arrange
        Map<RepasDuCycle, Commentaire> cellules = new HashMap<>();
        IntStream.rangeClosed(1, Retour.CELLULES_MAX).forEach(jour -> cellules.put(new RepasDuCycle(jour, diner), new Commentaire("x")));

        // Act
        Retour retour = new Retour(Optional.empty(), cellules);

        // Assert
        assertThat(retour.cellules()).hasSize(Retour.CELLULES_MAX);
    }

    @Test
    void doitRefuserUneVersionDeRegleFigeeNegative() {
        // Arrange
        RegleAppliquee regle = regle(Optional.empty());

        // Act & Assert
        assertThatIllegalArgumentException().isThrownBy(() -> new RegleFigee(regle, -1));
    }

    @Test
    void doitAppliquerLesReglesFigeesDansLeurOrdre() {
        // Arrange
        RegleAppliquee premiere = regle(Optional.empty());
        RegleAppliquee seconde = regle(Optional.of(camp));

        // Act
        List<RegleAppliquee> appliquees = new ReglesFigees(Instant.EPOCH, List.of(new RegleFigee(premiere, 0), new RegleFigee(seconde, 2)))
                .appliquees();

        // Assert
        assertThat(appliquees).containsExactly(premiere, seconde);
    }

    @Test
    void doitViserUnSiteTypeSansPortee() {
        // Arrange
        RegleAppliquee regle = regle(Optional.empty());

        // Act
        boolean visee = regle.vise(Optional.of(camp));

        // Assert
        assertThat(visee).isTrue();
    }

    @Test
    void doitViserUnSiteSansTypeSansPortee() {
        // Arrange
        RegleAppliquee regle = regle(Optional.empty());

        // Act
        boolean visee = regle.vise(Optional.empty());

        // Assert
        assertThat(visee).isTrue();
    }

    @Test
    void doitViserLesSitesDuTypeDeSaPortee() {
        // Arrange
        RegleAppliquee regle = regle(Optional.of(camp));

        // Act
        boolean visee = regle.vise(Optional.of(camp));

        // Assert
        assertThat(visee).isTrue();
    }

    @Test
    void doitNeViserAucunSiteDUnAutreType() {
        // Arrange
        RegleAppliquee regle = regle(Optional.of(camp));

        // Act
        boolean visee = regle.vise(Optional.of(new TypeSiteId(UUID.randomUUID())));

        // Assert
        assertThat(visee).isFalse();
    }

    @Test
    void doitNeViserAucunSiteSansTypeAvecUnePortee() {
        // Arrange
        RegleAppliquee regle = regle(Optional.of(camp));

        // Act
        boolean visee = regle.vise(Optional.empty());

        // Assert
        assertThat(visee).isFalse();
    }

    @Test
    void doitFigerUneRegleAvecSaPorteeEtSaVersion() {
        // Arrange
        RegleComposition regle = RegleComposition.creer(new RegleId(UUID.randomUUID()), locataire,
                new RegleComposition.Definition(new CodeStrategie("repetition"), CompositionFabrique.seuil(Optional.of(7)), Severite.BLOQUANTE,
                        true, Optional.of(camp)), CREATION);

        // Act
        RegleFigee figee = regle.figee();

        // Assert
        assertThat(List.of(figee.regle().portee(), figee.version())).containsExactly(Optional.of(camp), regle.revision().version().numero());
    }

    @Test
    void doitRefuserUnTypeDeSiteSansValeur() {
        // Act & Assert
        assertThatExceptionOfType(NullPointerException.class).isThrownBy(() -> new TypeSiteId(null));
    }

    @ParameterizedTest
    @EnumSource(EtatCycle.class)
    void doitNeReprendreQuUnCycleApprouve(EtatCycle etat) {
        // Act
        boolean seReprend = etat.seReprend();

        // Assert
        assertThat(seReprend).isEqualTo(etat == EtatCycle.APPROUVE);
    }

    private RegleAppliquee regle(Optional<TypeSiteId> portee) {
        return new RegleAppliquee(new RegleId(UUID.randomUUID()), new CodeStrategie("repetition"), CompositionFabrique.seuil(Optional.of(7)),
                Severite.BLOQUANTE, portee);
    }

    /** Brouillon de 14 jours à la version 1, dont le premier dîner a ces choix. */
    private CycleMenus composeAuJour(List<RecetteId> choix) {
        CycleMenus cycle = MenuFabrique.brouillon(locataire, MenuFabrique.site(), 14, "2026-11-02");
        cycle.composer(premierDiner, new ChoixRepas(choix), Optional.empty(), CompositionFabrique.modification(0, CompositionFabrique.CHEF));
        return cycle;
    }

    /** Brouillon à la version 2 dont le premier dîner est le poulet placé par une recommandation acceptée. */
    private CycleMenus recommandeAuJour() {
        CycleMenus cycle = composeAuJour(List.of(soupe));
        cycle.accepter(premierDiner, new ChoixRepas(List.of(poulet)), CycleMenus.Remplacement.recommandation(poulet, Optional.empty()),
                CompositionFabrique.modification(1, CompositionFabrique.CHEF));
        return cycle;
    }

    /** Cycle soumis par le chef, à la version 3. */
    private CycleMenus soumis() {
        CycleMenus cycle = recommandeAuJour();
        cycle.soumettre(CONFORME, CompositionFabrique.modification(2, CompositionFabrique.CHEF));
        return cycle;
    }

    /** Cycle approuvé par la gestion de contrats, à la version 4. */
    private CycleMenus approuve() {
        CycleMenus cycle = soumis();
        cycle.approuver(CompositionFabrique.sansRegle(), CompositionFabrique.modification(3, CompositionFabrique.CONTRATS));
        return cycle;
    }
}
