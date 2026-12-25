package ca.vinaitsolution.vinafoodservice.menu.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.CreerNouvelleVersionCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.DeciderCycleCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.CreerNouvelleVersionGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.DeciderCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.ControlerCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.HistoriqueCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.LireCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.ControlerCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.HistoriqueCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire.LireCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Controles;
import ca.vinaitsolution.vinafoodservice.menu.application.service.PopularitesDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.ReglesApplicables;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.RetourValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleLuVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.HistoriqueCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RapportControleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.RegleComposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.NouvelleVersionExistante;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.TransitionInvalide;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.ControleCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ChoixRepas;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RapportControle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleFigee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeSiteId;
import ca.vinaitsolution.vinafoodservice.menu.doublure.BottinMenuFixe;
import ca.vinaitsolution.vinafoodservice.menu.doublure.ClassementMetsRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CycleMenusLectureMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CycleMenusRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.DecisionsRecommandationMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.MenuFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.PopularitesMenuFixes;
import ca.vinaitsolution.vinafoodservice.menu.doublure.RegleCompositionRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.SitesMenuFixes;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Nouvelle version d'un cycle approuvé, retour commenté par cellule, règles figées à l'approbation et filtrées par type de site, noms
 * lisibles des auteurs (VF-90, ADR 0205), sur doublures.
 */
class VersionsCycleApplicationTest {

    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();
    private static final PorteeUtilisateur HORS_PORTEE = permission -> Optional.of(Set.of(UUID.randomUUID()));
    private static final AnnuaireAuteurs ANNUAIRE = (tenant, auteur) -> CompositionFabrique.CHEF.equals(auteur)
            ? Optional.of("Chef Tremblay") : Optional.empty();
    private static final LocalDate LUNDI = LocalDate.parse("2026-11-02");

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final HorlogeReglable horloge = new HorlogeReglable(CompositionFabrique.MAINTENANT);
    private final CycleMenusRepositoryMemoire cycles = new CycleMenusRepositoryMemoire();
    private final CycleMenusLectureMemoire lecture = new CycleMenusLectureMemoire(cycles);
    private final RegleCompositionRepositoryMemoire regles = new RegleCompositionRepositoryMemoire();
    private final BottinMenuFixe bottin = new BottinMenuFixe();
    private final UUID site = UUID.randomUUID();
    private final TypeSiteId camp = new TypeSiteId(UUID.randomUUID());
    private final SitesMenuFixes sites = new SitesMenuFixes().avecType(site, camp);
    private final TypeRepasId diner = new TypeRepasId(bottin.reference(ReferencesMenu.Usage.TYPES_REPAS, "DINER", true));
    private final RecetteId pate = bottin.mets("Pâté chinois", null);
    private final AccesCycle acces = new AccesCycle(cycles, TOUT_LE_TENANT);
    private final ReglesApplicables applicables = new ReglesApplicables(regles, sites);
    private final DeciderCycleGestionnaire decision = new DeciderCycleGestionnaire(acces, new DeciderCycleGestionnaire.Services(applicables,
            new RetourValidation(bottin), new DecisionsRecommandationMemoire(), horloge));
    private final CreerNouvelleVersionGestionnaire nouvelleVersion = new CreerNouvelleVersionGestionnaire(acces,
            new CreerNouvelleVersionGestionnaire.Services(UUID::randomUUID, horloge));

    @Test
    void doitCreerUneNouvelleVersionEnBrouillonLieeALaPrecedente() {
        // Arrange
        CycleMenus approuve = approuve();

        // Act
        CycleId cree = nouvelleVersion.traiter(new CreerNouvelleVersionCommande(locataire, approuve.id(), CompositionFabrique.CHEF));

        // Assert
        CycleMenus lue = cycles.charger(locataire, cree).orElseThrow();
        assertThat(List.of(lue.etat(), lue.lignee().numero(), lue.lignee().precedente(), lue.repas()))
                .containsExactly(EtatCycle.BROUILLON, 2, Optional.of(approuve.id()), approuve.repas());
    }

    @Test
    void doitRefuserUneSecondeNouvelleVersionDuMemeCycle() {
        // Arrange
        CycleMenus approuve = approuve();
        CreerNouvelleVersionCommande commande = new CreerNouvelleVersionCommande(locataire, approuve.id(), CompositionFabrique.CHEF);
        nouvelleVersion.traiter(commande);

        // Act & Assert
        assertThatExceptionOfType(NouvelleVersionExistante.class).isThrownBy(() -> nouvelleVersion.traiter(commande));
    }

    @Test
    void doitRefuserUneNouvelleVersionDUnBrouillon() {
        // Arrange
        CycleMenus brouillon = compose();
        cycles.ajouter(brouillon);
        CreerNouvelleVersionCommande commande = new CreerNouvelleVersionCommande(locataire, brouillon.id(), CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(TransitionInvalide.class).isThrownBy(() -> nouvelleVersion.traiter(commande));
    }

    @Test
    void doitTaireUnCycleHorsPorteeALaNouvelleVersion() {
        // Arrange
        CycleMenus approuve = approuve();
        CreerNouvelleVersionGestionnaire horsPortee = new CreerNouvelleVersionGestionnaire(new AccesCycle(cycles, HORS_PORTEE),
                new CreerNouvelleVersionGestionnaire.Services(UUID::randomUUID, horloge));
        CreerNouvelleVersionCommande commande = new CreerNouvelleVersionCommande(locataire, approuve.id(), CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(CycleIntrouvable.class).isThrownBy(() -> horsPortee.traiter(commande));
    }

    @Test
    void doitRemplacerLaVersionPrecedenteALApprobationDeLaNouvelle() {
        // Arrange
        CycleMenus approuve = approuve();
        CycleId cree = nouvelleVersion.traiter(new CreerNouvelleVersionCommande(locataire, approuve.id(), CompositionFabrique.CHEF));
        soumettreEnregistre(cree);

        // Act
        decision.traiter(approbation(cree, 1));

        // Assert
        assertThat(List.of(cycles.charger(locataire, approuve.id()).orElseThrow().etat(), cycles.charger(locataire, cree).orElseThrow().etat()))
                .containsExactly(EtatCycle.REMPLACE, EtatCycle.APPROUVE);
    }

    @Test
    void doitLaisserIntacteUnePrecedenteQuiNEstPlusApprouvee() {
        // Arrange
        CycleMenus approuve = approuve();
        CycleId cree = nouvelleVersion.traiter(new CreerNouvelleVersionCommande(locataire, approuve.id(), CompositionFabrique.CHEF));
        CycleMenus precedente = cycles.charger(locataire, approuve.id()).orElseThrow();
        precedente.remplacer(CompositionFabrique.modification(4, CompositionFabrique.CONTRATS));
        cycles.enregistrer(precedente, new VersionAgregat(4));
        soumettreEnregistre(cree);

        // Act
        decision.traiter(approbation(cree, 1));

        // Assert
        assertThat(cycles.charger(locataire, approuve.id()).orElseThrow().revision().version()).isEqualTo(new VersionAgregat(5));
    }

    @Test
    void doitFigerALApprobationLesReglesActivesQuiVisentLeTypeDuSite() {
        // Arrange
        RegleComposition pourTous = ajouterRegle(Optional.empty());
        RegleComposition pourLeCamp = ajouterRegle(Optional.of(camp));
        ajouterRegle(Optional.of(new TypeSiteId(UUID.randomUUID())));
        CycleMenus soumis = soumis();

        // Act
        decision.traiter(approbation(soumis.id(), 3));

        // Assert
        assertThat(cycles.charger(locataire, soumis.id()).orElseThrow().validation().reglesFigees()).get()
                .extracting(figees -> figees.regles().stream().map(figee -> figee.regle().id()).toList())
                .asInstanceOf(InstanceOfAssertFactories.list(RegleId.class)).containsExactlyInAnyOrder(pourTous.id(), pourLeCamp.id());
    }

    @Test
    void doitNeLireLeTypeDuSiteQueSiUneRegleAUnePortee() {
        // Arrange
        ajouterRegle(Optional.empty());

        // Act
        List<RegleFigee> figees = applicables.auSite(locataire, new SiteId(site));

        // Assert
        assertThat(List.of(figees.size(), sites.lecturesDeType())).containsExactly(1, 0);
    }

    @Test
    void doitControlerUnCycleApprouveAvecSesReglesFigees() {
        // Arrange
        CycleMenus soumis = soumis();
        decision.traiter(approbation(soumis.id(), 3));
        ajouterRegle(Optional.empty());
        ControlerCycleGestionnaire controle = new ControlerCycleGestionnaire(new AccesLectureCycle(lecture, TOUT_LE_TENANT), controles(), horloge);

        // Act
        Optional<RapportControleVue> rapport = controle.traiter(new ControlerCycleRequete(locataire, soumis.id(), Optional.of(LUNDI)));

        // Assert
        assertThat(rapport).get().extracting(RapportControleVue::rapport).extracting(RapportControle::resultats)
                .asInstanceOf(InstanceOfAssertFactories.LIST).isEmpty();
        assertThat(rapport.orElseThrow().reglesFigeesLe()).contains(CompositionFabrique.MAINTENANT);
    }

    @Test
    void doitControlerUnBrouillonAvecLesReglesActivesDeSonSite() {
        // Arrange
        CycleMenus brouillon = compose();
        cycles.ajouter(brouillon);
        ajouterRegle(Optional.of(camp));
        ControlerCycleGestionnaire controle = new ControlerCycleGestionnaire(new AccesLectureCycle(lecture, TOUT_LE_TENANT), controles(), horloge);

        // Act
        Optional<RapportControleVue> rapport = controle.traiter(new ControlerCycleRequete(locataire, brouillon.id(), Optional.of(LUNDI)));

        // Assert
        assertThat(rapport).get().extracting(vue -> List.of(vue.rapport().resultats().size(), vue.reglesFigeesLe()))
                .isEqualTo(List.of(1, Optional.empty()));
    }

    @Test
    void doitRetournerAvecDesCommentairesParCellule() {
        // Arrange
        CycleMenus soumis = soumis();
        DeciderCycleCommande.Decision retour = DeciderCycleCommande.Decision.retour(Optional.empty(),
                List.of(new DeciderCycleCommande.CelluleSaisie(1, diner.valeur(), "Trop salé")));

        // Act
        decision.traiter(new DeciderCycleCommande(locataire, soumis.id(), retour, new VersionAgregat(3), CompositionFabrique.CONTRATS));

        // Assert
        CycleMenus lu = cycles.charger(locataire, soumis.id()).orElseThrow();
        assertThat(List.of(lu.etat(), lu.validation().cellules().size(), lu.validation().commentaire().isPresent()))
                .containsExactly(EtatCycle.RETOURNE, 1, false);
    }

    @Test
    void doitNommerChaqueErreurDesCellulesDuRetour() {
        // Arrange
        CycleMenus soumis = soumis();
        DeciderCycleCommande.Decision retour = DeciderCycleCommande.Decision.retour(Optional.of(" "), List.of(
                new DeciderCycleCommande.CelluleSaisie(null, null, ""),
                new DeciderCycleCommande.CelluleSaisie(15, UUID.randomUUID(), "Hors cycle"),
                new DeciderCycleCommande.CelluleSaisie(1, diner.valeur(), "Premier"),
                new DeciderCycleCommande.CelluleSaisie(1, diner.valeur(), "Doublon")));
        DeciderCycleCommande commande = new DeciderCycleCommande(locataire, soumis.id(), retour, new VersionAgregat(3), CompositionFabrique.CONTRATS);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> decision.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactlyInAnyOrder(
                        new ErreurChamp("commentaires[0].jour", CycleMenus.CELLULE_HORS_CYCLE),
                        new ErreurChamp("commentaires[0].typeRepasId", RetourValidation.TYPE_REPAS_INCONNU),
                        new ErreurChamp("commentaires[0].commentaire", "menu.cycle.commentaire-invalide"),
                        new ErreurChamp("commentaires[1].jour", CycleMenus.CELLULE_HORS_CYCLE),
                        new ErreurChamp("commentaires[1].typeRepasId", RetourValidation.TYPE_REPAS_INCONNU),
                        new ErreurChamp("commentaires[3]", RetourValidation.CELLULE_EN_DOUBLE));
    }

    @Test
    void doitExigerUnCommentaireGeneralSansCellule() {
        // Arrange
        CycleMenus soumis = soumis();
        DeciderCycleCommande commande = new DeciderCycleCommande(locataire, soumis.id(), DeciderCycleCommande.Decision.retour(Optional.of(" ")),
                new VersionAgregat(3), CompositionFabrique.CONTRATS);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> decision.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("commentaire", "menu.cycle.commentaire-invalide"));
    }

    @Test
    void doitRefuserPlusDeCentCellulesAvantTouteLecture() {
        // Arrange
        // Cycle inconnu : le lire rendrait CycleIntrouvable ; la borne passe avant toute lecture.
        CycleId inconnu = new CycleId(UUID.randomUUID());
        List<DeciderCycleCommande.CelluleSaisie> cellules = new ArrayList<>();
        IntStream.rangeClosed(0, 100).forEach(rang -> cellules.add(new DeciderCycleCommande.CelluleSaisie(1, UUID.randomUUID(), "x")));
        DeciderCycleCommande commande = new DeciderCycleCommande(locataire, inconnu,
                DeciderCycleCommande.Decision.retour(Optional.empty(), cellules), new VersionAgregat(3), CompositionFabrique.CONTRATS);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> decision.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("commentaires", "menu.retour.cellules-trop-nombreuses"));
    }

    @Test
    void doitNommerLesPersonnesDuCycleLu() {
        // Arrange
        CycleMenus approuve = approuve();
        CycleId cree = nouvelleVersion.traiter(new CreerNouvelleVersionCommande(locataire, approuve.id(), CompositionFabrique.CHEF));
        LireCycleGestionnaire lire = new LireCycleGestionnaire(lecture, bottin, TOUT_LE_TENANT, ANNUAIRE);

        // Act
        Optional<CycleLuVue> lu = lire.traiter(new LireCycleRequete(locataire, cree));

        // Assert
        assertThat(lu).get().extracting(CycleLuVue::noms).isEqualTo(Map.of(CompositionFabrique.CHEF.sujet(), "Chef Tremblay"));
    }

    @Test
    void doitNommerLesAuteursDeLHistorique() {
        // Arrange
        CycleMenus compose = MenuFabrique.brouillon(locataire, new SiteId(site), 14, "2026-11-02");
        cycles.ajouter(compose);
        HistoriqueCycleGestionnaire historique = new HistoriqueCycleGestionnaire(new AccesLectureCycle(lecture, TOUT_LE_TENANT), cycles, ANNUAIRE);
        compose.composer(new RepasDuCycle(1, diner), new ChoixRepas(List.of(pate)), Optional.empty(),
                CompositionFabrique.modification(0, CompositionFabrique.CHEF));
        compose.composer(new RepasDuCycle(2, diner), new ChoixRepas(List.of(pate)), Optional.empty(),
                CompositionFabrique.modification(1, new Acteur("conseillere")));
        compose.composer(new RepasDuCycle(3, diner), new ChoixRepas(List.of(pate)), Optional.empty(),
                CompositionFabrique.modification(2, CompositionFabrique.CHEF));
        cycles.enregistrer(compose, new VersionAgregat(0));

        // Act
        Optional<HistoriqueCycleVue> vue = historique.traiter(new HistoriqueCycleRequete(locataire, compose.id(), new Pagination(1, 10)));

        // Assert
        assertThat(vue).get().extracting(HistoriqueCycleVue::noms).isEqualTo(Map.of(CompositionFabrique.CHEF.sujet(), "Chef Tremblay"));
    }

    private Controles controles() {
        return new Controles(applicables, new ClassementMetsRepositoryMemoire(), bottin,
                new Controles.Chiffres(bottin, new PopularitesDuCycle(new PopularitesMenuFixes())), new ControleCycle(ApplicationComposition.registre()));
    }

    /** Règle active « répétition » (seuil 7 jours), en avertissement, de cette portée. */
    private RegleComposition ajouterRegle(Optional<TypeSiteId> portee) {
        RegleComposition regle = RegleComposition.creer(new RegleId(UUID.randomUUID()), locataire,
                new RegleComposition.Definition(new CodeStrategie("repetition"), CompositionFabrique.seuil(Optional.of(7)), Severite.AVERTISSEMENT,
                        true, portee), new Acte(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT));
        regles.ajouter(regle);
        return regle;
    }

    /** Brouillon de 14 jours du site, à la version 1, qui sert le pâté chinois au dîner des jours 1 et 3. */
    private CycleMenus compose() {
        CycleMenus cycle = MenuFabrique.brouillon(locataire, new SiteId(site), 14, "2026-11-02");
        cycle.composer(new RepasDuCycle(1, diner), new ChoixRepas(List.of(pate)), Optional.empty(),
                CompositionFabrique.modification(0, CompositionFabrique.CHEF));
        cycle.composer(new RepasDuCycle(3, diner), new ChoixRepas(List.of(pate)), Optional.empty(),
                CompositionFabrique.modification(1, CompositionFabrique.CHEF));
        return cycle;
    }

    /** Cycle soumis par le chef, à la version 3. */
    private CycleMenus soumis() {
        CycleMenus cycle = compose();
        cycle.soumettre(new RapportControle(List.of()), CompositionFabrique.modification(2, CompositionFabrique.CHEF));
        cycles.ajouter(cycle);
        return cycles.charger(locataire, cycle.id()).orElseThrow();
    }

    /** Cycle approuvé par la gestion de contrats, à la version 4. */
    private CycleMenus approuve() {
        CycleMenus soumis = soumis();
        decision.traiter(approbation(soumis.id(), 3));
        return cycles.charger(locataire, soumis.id()).orElseThrow();
    }

    /** Soumet par le chef la nouvelle version enregistrée (version 0 → 1). */
    private void soumettreEnregistre(CycleId cree) {
        CycleMenus lu = cycles.charger(locataire, cree).orElseThrow();
        lu.soumettre(new RapportControle(List.of()), CompositionFabrique.modification(0, CompositionFabrique.CHEF));
        cycles.enregistrer(lu, new VersionAgregat(0));
    }

    private DeciderCycleCommande approbation(CycleId cycle, long versionLue) {
        return new DeciderCycleCommande(locataire, cycle, DeciderCycleCommande.Decision.approbation(), new VersionAgregat(versionLue),
                CompositionFabrique.CONTRATS);
    }
}
