package ca.vinaitsolution.vinafoodservice.menu.application;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.ComposerRepasCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.DeciderCycleCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.SoumettreCycleCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.ComposerRepasGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.DeciderCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.SoumettreCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReferencesMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Controles;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.RepasValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.VariantesValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ModificationMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleIntrouvable;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleNonConforme;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.CycleVide;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.ValidationParLAuteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeRepasId;
import ca.vinaitsolution.vinafoodservice.menu.doublure.BottinMenuFixe;
import ca.vinaitsolution.vinafoodservice.menu.doublure.ClassementMetsRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CycleMenusRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.MenuFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.RegleCompositionRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.support.HorlogeReglable;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Composition des repas, soumission et décision d'un cycle sur doublures (VF-08, CA-13, CA-14, CA-16, CA-17). */
class CommandesCompositionTest {

    private static final PorteeUtilisateur TOUT_LE_TENANT = permission -> Optional.empty();

    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final HorlogeReglable horloge = new HorlogeReglable(CompositionFabrique.MAINTENANT);
    private final CycleMenusRepositoryMemoire cycles = new CycleMenusRepositoryMemoire();
    private final BottinMenuFixe bottin = new BottinMenuFixe();
    private final UUID diner = bottin.reference(ReferencesMenu.Usage.TYPES_REPAS, "DINER", true);
    private final UUID retire = bottin.reference(ReferencesMenu.Usage.TYPES_REPAS, "BRUNCH", false);
    private final RecetteId pate = bottin.mets("Pâté chinois", null);
    private final RecetteId soupe = bottin.mets("Soupe aux pois", null);
    private final AccesCycle acces = new AccesCycle(cycles, TOUT_LE_TENANT);
    private final RegleCompositionRepositoryMemoire regles = new RegleCompositionRepositoryMemoire();
    private final Controles controles = ApplicationComposition.controles(regles, new ClassementMetsRepositoryMemoire(), bottin);
    private final ComposerRepasGestionnaire composition = new ComposerRepasGestionnaire(acces, new RepasValidation(bottin, bottin, new VariantesValidation(bottin)), horloge);
    private final SoumettreCycleGestionnaire soumission = new SoumettreCycleGestionnaire(acces, controles, horloge);
    private final DeciderCycleGestionnaire decision = ApplicationComposition.decision(acces, regles, bottin, horloge);
    private final CycleMenus cycle = MenuFabrique.brouillon(locataire, MenuFabrique.site(), 7, "2026-11-02");

    @Test
    void doitComposerUnRepasDansLOrdreServiEtTracerLeRemplacement() {
        // Arrange
        cycles.ajouter(cycle);

        // Act
        VersionEnregistreeVue version = composition.traiter(composer(1, diner, List.of(soupe.valeur(), pate.valeur()), Optional.of("Livraison")));

        // Assert
        assertThat(version).isEqualTo(new VersionEnregistreeVue(1));
        assertThat(cycles.charger(locataire, cycle.id()).orElseThrow().repas())
                .containsEntry(new RepasDuCycle(1, new TypeRepasId(diner)), List.of(soupe, pate));
        assertThat(cycles.modifications(locataire, cycle.id(), new Pagination(1, 10)).elements()).singleElement()
                .satisfies(trace -> assertThat(trace.motif()).contains("Livraison"))
                .extracting(ModificationMenuVue::choix).isEqualTo(new ModificationMenuVue.Choix(List.of(), List.of(soupe.valeur(), pate.valeur())));
    }

    @Test
    void doitEffacerUnRepasComposeSansChoix() {
        // Arrange
        cycles.ajouter(cycle);
        composition.traiter(composer(1, diner, List.of(pate.valeur()), Optional.empty()));
        ComposerRepasCommande effacement = new ComposerRepasCommande(locataire, cycle.id(), new ComposerRepasCommande.Repas(1, diner, List.of()),
                Optional.empty(), new VersionAgregat(1), CompositionFabrique.CHEF);

        // Act
        composition.traiter(effacement);

        // Assert
        assertThat(cycles.charger(locataire, cycle.id()).orElseThrow().repas()).isEmpty();
    }

    @Test
    void doitRapporterEnsembleLeJourLeTypeDeRepasLeMetsInconnuEtLeMotif() {
        // Arrange
        cycles.ajouter(cycle);
        ComposerRepasCommande commande = composer(9, retire, List.of(pate.valeur(), UUID.randomUUID()), Optional.of("x".repeat(501)));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> composition.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .extracting(ErreurChamp::champ).containsExactly("jour", "typeRepasId", "choix[1]", "motif");
    }

    @Test
    void doitRefuserUnChoixAbsentASonRangSansRienComposer() {
        // Arrange
        cycles.ajouter(cycle);
        ComposerRepasCommande commande = composer(1, diner, Arrays.asList(pate.valeur(), null), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> composition.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("choix[1]", RepasValidation.METS_INCONNU));
    }

    @Test
    void doitRefuserUnRepasSansTypeNiChoixDistincts() {
        // Arrange
        cycles.ajouter(cycle);
        ComposerRepasCommande commande = composer(1, null, List.of(pate.valeur(), pate.valeur()), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> composition.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("typeRepasId", RepasValidation.TYPE_REPAS_INCONNU),
                        new ErreurChamp("choix", "menu.repas.choix-en-double"));
    }

    @Test
    void doitRefuserUneCompositionSurUneVersionDepassee() {
        // Arrange
        cycles.ajouter(cycle);
        composition.traiter(composer(1, diner, List.of(pate.valeur()), Optional.empty()));
        ComposerRepasCommande perimee = new ComposerRepasCommande(locataire, cycle.id(), new ComposerRepasCommande.Repas(2, diner,
                List.of(soupe.valeur())), Optional.empty(), VersionAgregat.INITIALE, CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(ModificationConcurrente.class).isThrownBy(() -> composition.traiter(perimee));
    }

    @Test
    void doitTaireUnCycleHorsDeLaPortee() {
        // Arrange
        cycles.ajouter(cycle);
        ComposerRepasGestionnaire horsPortee = new ComposerRepasGestionnaire(new AccesCycle(cycles,
                permission -> Optional.of(Set.of(UUID.randomUUID()))), new RepasValidation(bottin, bottin, new VariantesValidation(bottin)), horloge);
        ComposerRepasCommande commande = composer(1, diner, List.of(pate.valeur()), Optional.empty());

        // Act & Assert
        assertThatExceptionOfType(CycleIntrouvable.class).isThrownBy(() -> horsPortee.traiter(commande));
    }

    @Test
    void doitSoumettreUnCycleComposeSansRegleBloquante() {
        // Arrange
        cycles.ajouter(cycle);
        composition.traiter(composer(1, diner, List.of(pate.valeur()), Optional.empty()));

        // Act
        VersionEnregistreeVue version = soumission.traiter(new SoumettreCycleCommande(locataire, cycle.id(), new VersionAgregat(1),
                CompositionFabrique.CHEF));

        // Assert
        assertThat(version).isEqualTo(new VersionEnregistreeVue(2));
        CycleMenus soumis = cycles.charger(locataire, cycle.id()).orElseThrow();
        assertThat(soumis.etat()).isEqualTo(EtatCycle.EN_VALIDATION);
        assertThat(soumis.validation().estSoumisePar(CompositionFabrique.CHEF)).isTrue();
    }

    @Test
    void doitRefuserDeSoumettreUnCycleVide() {
        // Arrange
        cycles.ajouter(cycle);
        SoumettreCycleCommande commande = new SoumettreCycleCommande(locataire, cycle.id(), VersionAgregat.INITIALE, CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(CycleVide.class).isThrownBy(() -> soumission.traiter(commande));
    }

    @Test
    void doitRefuserDeSoumettreUnCycleQuiVioleUneRegleBloquante() {
        // Arrange
        ApplicationComposition.Bloquante bloquante = ApplicationComposition.bloquante(locataire, bottin);
        cycles.ajouter(cycle);
        composition.traiter(composer(1, diner, List.of(bloquante.premier().valeur(), bloquante.second().valeur()), Optional.empty()));
        SoumettreCycleGestionnaire controlee = new SoumettreCycleGestionnaire(acces, bloquante.controles(), horloge);
        SoumettreCycleCommande commande = new SoumettreCycleCommande(locataire, cycle.id(), new VersionAgregat(1), CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(CycleNonConforme.class).isThrownBy(() -> controlee.traiter(commande));
    }

    @Test
    void doitApprouverUnCycleSoumisParUneAutrePersonne() {
        // Arrange
        soumettre();

        // Act
        VersionEnregistreeVue version = decision.traiter(new DeciderCycleCommande(locataire, cycle.id(),
                DeciderCycleCommande.Decision.approbation(), new VersionAgregat(2), CompositionFabrique.CONTRATS));

        // Assert
        assertThat(version).isEqualTo(new VersionEnregistreeVue(3));
        assertThat(cycles.charger(locataire, cycle.id()).orElseThrow().etat()).isEqualTo(EtatCycle.APPROUVE);
    }

    @Test
    void doitRetournerUnCycleSoumisAvecSonCommentaire() {
        // Arrange
        soumettre();

        // Act
        decision.traiter(new DeciderCycleCommande(locataire, cycle.id(), DeciderCycleCommande.Decision.retour(Optional.of("Trop de porc")),
                new VersionAgregat(2), CompositionFabrique.CONTRATS));

        // Assert
        CycleMenus retourne = cycles.charger(locataire, cycle.id()).orElseThrow();
        assertThat(retourne.etat()).isEqualTo(EtatCycle.RETOURNE);
        assertThat(retourne.validation().commentaire()).get().extracting(Commentaire::valeur).isEqualTo("Trop de porc");
    }

    @Test
    void doitExigerUnCommentaireAuRetour() {
        // Arrange
        soumettre();
        DeciderCycleCommande commande = new DeciderCycleCommande(locataire, cycle.id(), DeciderCycleCommande.Decision.retour(Optional.empty()),
                new VersionAgregat(2), CompositionFabrique.CONTRATS);

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> decision.traiter(commande))
                .extracting(ValidationEchouee::erreurs, InstanceOfAssertFactories.list(ErreurChamp.class))
                .extracting(ErreurChamp::champ).containsExactly("commentaire");
    }

    @Test
    void doitRefuserQueLAuteurDeLaSoumissionDecide() {
        // Arrange
        soumettre();
        DeciderCycleCommande commande = new DeciderCycleCommande(locataire, cycle.id(), DeciderCycleCommande.Decision.approbation(),
                new VersionAgregat(2), CompositionFabrique.CHEF);

        // Act & Assert
        assertThatExceptionOfType(ValidationParLAuteur.class).isThrownBy(() -> decision.traiter(commande));
    }

    @Test
    void doitTaireAuValidateurUnCycleHorsDeSaPortee() {
        // Arrange
        soumettre();
        DeciderCycleGestionnaire horsPortee = ApplicationComposition.decision(new AccesCycle(cycles,
                permission -> "menu.valider".equals(permission) ? Optional.of(Set.of()) : Optional.empty()), regles, bottin, horloge);
        DeciderCycleCommande commande = new DeciderCycleCommande(locataire, cycle.id(), DeciderCycleCommande.Decision.approbation(),
                new VersionAgregat(2), CompositionFabrique.CONTRATS);

        // Act & Assert
        assertThatExceptionOfType(CycleIntrouvable.class).isThrownBy(() -> horsPortee.traiter(commande));
    }

    private void soumettre() {
        cycles.ajouter(cycle);
        composition.traiter(composer(1, diner, List.of(pate.valeur()), Optional.empty()));
        soumission.traiter(new SoumettreCycleCommande(locataire, cycle.id(), new VersionAgregat(1), CompositionFabrique.CHEF));
    }

    /** Composition du repas sur la version courante du cycle, par le chef de production. */
    private ComposerRepasCommande composer(int jour, UUID typeRepas, List<UUID> choix, Optional<String> motif) {
        long version = cycles.charger(locataire, cycle.id()).orElseThrow().revision().version().numero();
        return new ComposerRepasCommande(locataire, cycle.id(), new ComposerRepasCommande.Repas(jour, typeRepas, choix), motif,
                new VersionAgregat(version), CompositionFabrique.CHEF);
    }
}
