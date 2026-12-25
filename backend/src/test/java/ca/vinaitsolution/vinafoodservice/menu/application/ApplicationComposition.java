package ca.vinaitsolution.vinafoodservice.menu.application;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire.DeciderCycleGestionnaire;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Controles;
import ca.vinaitsolution.vinafoodservice.menu.application.service.PopularitesDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.ReglesApplicables;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.RetourValidation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ClassementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.RegleComposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueCouvertureTypes;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueEquilibreCout;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueHarmonie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueNonRedondance;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiquePopulariteMinimale;
import ca.vinaitsolution.vinafoodservice.menu.domaine.politique.PolitiqueRepetition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.ControleCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.service.RegistreStrategies;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeStrategie;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamillesDuMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;
import ca.vinaitsolution.vinafoodservice.menu.doublure.BottinMenuFixe;
import ca.vinaitsolution.vinafoodservice.menu.doublure.ClassementMetsRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.CompositionFabrique;
import ca.vinaitsolution.vinafoodservice.menu.doublure.DecisionsRecommandationMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.PopularitesMenuFixes;
import ca.vinaitsolution.vinafoodservice.menu.doublure.RegleCompositionRepositoryMemoire;
import ca.vinaitsolution.vinafoodservice.menu.doublure.SitesMenuFixes;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Assemblage d'essai de la composition des menus (VF-08, VF-17) : les six stratégies du logiciel, des règles et des classements fictifs. */
final class ApplicationComposition {

    private ApplicationComposition() {
    }

    /** Registre des six stratégies offertes, comme en production. */
    static RegistreStrategies registre() {
        return new RegistreStrategies(List.of(new PolitiqueNonRedondance(), new PolitiqueHarmonie(), new PolitiqueEquilibreCout(),
                new PolitiqueRepetition(), new PolitiqueCouvertureTypes(), new PolitiquePopulariteMinimale()));
    }

    static Controles controles(RegleCompositionRepositoryMemoire regles, ClassementMetsRepositoryMemoire classements, BottinMenuFixe bottin) {
        return controles(regles, classements, bottin, new PopularitesMenuFixes());
    }

    /** Contrôles qui lisent la popularité prévue des repas dans cette doublure (VF-17). */
    static Controles controles(RegleCompositionRepositoryMemoire regles, ClassementMetsRepositoryMemoire classements, BottinMenuFixe bottin,
                               PopularitesMenuFixes popularites) {
        return new Controles(new ReglesApplicables(regles, new SitesMenuFixes()), classements, bottin,
                new Controles.Chiffres(bottin, new PopularitesDuCycle(popularites)), new ControleCycle(registre()));
    }

    /** Décision d'un cycle : règles du tenant figées à l'approbation, retour validé contre les références du bottin (VF-90). */
    static DeciderCycleGestionnaire decision(AccesCycle acces, RegleCompositionRepositoryMemoire regles, BottinMenuFixe bottin, Horloge horloge) {
        return new DeciderCycleGestionnaire(acces, new DeciderCycleGestionnaire.Services(new ReglesApplicables(regles, new SitesMenuFixes()),
                new RetourValidation(bottin), new DecisionsRecommandationMemoire(), horloge));
    }

    /** Règle active du tenant, créée par le chef de production. */
    static RegleComposition regle(LocataireId locataire, String strategie, ParametresRegle parametres, Severite severite) {
        return RegleComposition.creer(new RegleId(UUID.randomUUID()), locataire,
                new RegleComposition.Definition(new CodeStrategie(strategie), parametres, severite, true),
                new Acte(CompositionFabrique.CHEF, CompositionFabrique.MAINTENANT));
    }

    /** Mets classé dans ces familles, à la version 1. */
    static ClassementMets classe(LocataireId locataire, RecetteId recette, Set<FamilleId> familles) {
        return ClassementMets.jamaisClasse(locataire, recette)
                .remplacer(new FamillesDuMets(familles), CompositionFabrique.modification(0, CompositionFabrique.CHEF));
    }

    /** Deux mets de la volaille et une règle bloquante de non-redondance sur la volaille : les servir ensemble la viole. */
    static Bloquante bloquante(LocataireId locataire, BottinMenuFixe bottin) {
        FamilleId volaille = CompositionFabrique.famille();
        RecetteId premier = bottin.mets("Poulet au beurre", null);
        RecetteId second = bottin.mets("Pâté au poulet", null);
        RegleCompositionRepositoryMemoire regles = new RegleCompositionRepositoryMemoire();
        regles.ajouter(regle(locataire, "non-redondance", CompositionFabrique.familles(Set.of(volaille)), Severite.BLOQUANTE));
        ClassementMetsRepositoryMemoire classements = new ClassementMetsRepositoryMemoire();
        classements.enregistrer(classe(locataire, premier, Set.of(volaille)), VersionAgregat.INITIALE);
        classements.enregistrer(classe(locataire, second, Set.of(volaille)), VersionAgregat.INITIALE);
        return new Bloquante(premier, second, controles(regles, classements, bottin));
    }

    /** Mets qui violent ensemble la règle, et les contrôles qui la lisent. */
    record Bloquante(RecetteId premier, RecetteId second, Controles controles) {
    }
}
