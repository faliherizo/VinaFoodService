package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetExerciceVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.PrestataireSiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ParametresBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeService;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrestataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.RepartitionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SeuilsBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Tuples HQL des budgets → agrégat {@link Budget} et vues de lecture. */
public final class BudgetsPersistanceMappeur {

    private BudgetsPersistanceMappeur() {
    }

    /** En-tête (id, site, prestataire, nom, exercice, devise, révision, version, modifié par, le) et révisions avec leurs montants. */
    public static Budget budget(LocataireId locataire, Object[] entete, List<Object[]> revisions) {
        Budget.Affectation affectation = new Budget.Affectation(new SiteId((UUID) entete[1]), new Budget.Prestataire(
                new PrestataireId((UUID) entete[2]), (String) entete[3]), new Exercice(((Number) entete[4]).intValue()),
                new Devise(((String) entete[5]).strip()), periode(entete[10], entete[11]));
        Revision revision = new Revision(new VersionAgregat(((Number) entete[7]).longValue()), Optional.of(new Acteur((String) entete[8])),
                (Instant) entete[9]);
        return new Budget(new Budget.Identite(new BudgetId((UUID) entete[0]), locataire), affectation, revisions(revisions), revision);
    }

    /** Seuils et révision des paramètres (avertissement, critique, version, modifiés par, le). */
    public static ParametresBudget parametres(LocataireId locataire, Object[] colonnes) {
        return new ParametresBudget(locataire, new SeuilsBudget((BigDecimal) colonnes[0], (BigDecimal) colonnes[1]),
                new Revision(new VersionAgregat(((Number) colonnes[2]).longValue()), Optional.of(new Acteur((String) colonnes[3])),
                        (Instant) colonnes[4]));
    }

    /**
     * Ligne de la page des budgets (id, site, prestataire, nom, exercice, devise, révision courante, version, approuvée, montant
     * annuel, dernière révision approuvée, période du, au) ; le nom du site est ajouté par l'application.
     */
    public static BudgetVue ligne(Object[] colonnes) {
        boolean estApprouve = (Boolean) colonnes[8];
        return new BudgetVue((UUID) colonnes[0], new BudgetVue.Lieu((UUID) colonnes[1], "", (UUID) colonnes[2], (String) colonnes[3],
                periode(colonnes[11], colonnes[12])), ((Number) colonnes[4]).intValue(),
                (estApprouve ? EtatBudget.APPROUVE : EtatBudget.BROUILLON).name(), new BudgetVue.Revisions(((Number) colonnes[6]).intValue(),
                Optional.ofNullable((Number) colonnes[10]).map(Number::intValue)), (BigDecimal) colonnes[9], ((String) colonnes[5]).strip(),
                ((Number) colonnes[7]).longValue());
    }

    /**
     * Budget de l'exercice à partir de ses lignes (id, site, prestataire, nom, approuvé, mois, montant, période du, au) : une par
     * mois de la dernière révision approuvée, une seule sans mois ni montant s'il n'y en a aucune.
     */
    public static BudgetExerciceVue exercice(List<Object[]> lignes) {
        Object[] premiere = lignes.getFirst();
        Optional<RepartitionBudget> approuve = Optional.of(lignes).filter(toutes -> premiere[5] != null)
                .map(toutes -> new RepartitionBudget(toutes.stream().map(ligne -> (BigDecimal) ligne[6]).toList()));
        return new BudgetExerciceVue((UUID) premiere[0], (UUID) premiere[1], new PrestataireSiteFinanceVue((UUID) premiere[1],
                (UUID) premiere[2], (String) premiere[3]), Boolean.TRUE.equals(premiere[4]) ? EtatBudget.APPROUVE : EtatBudget.BROUILLON,
                approuve, periode(premiere[7], premiere[8]));
    }

    /** Période de service lue en base (colonnes {@code DATE}). */
    public static PeriodeService periode(Object du, Object au) {
        return new PeriodeService((LocalDate) du, (LocalDate) au);
    }

    /** Lignes (numéro, saisie par, le, approuvée par, le, mois, montant) triées par révision puis par mois. */
    private static List<Budget.RevisionBudget> revisions(List<Object[]> lignes) {
        Map<Integer, List<Object[]>> parNumero = new LinkedHashMap<>();
        lignes.forEach(ligne -> parNumero.computeIfAbsent(((Number) ligne[0]).intValue(), numero -> new ArrayList<>()).add(ligne));
        return parNumero.entrySet().stream().map(entree -> {
            Object[] premiere = entree.getValue().getFirst();
            Optional<Acte> approbation = Optional.ofNullable((String) premiere[3]).map(par -> new Acte(new Acteur(par), (Instant) premiere[4]));
            return new Budget.RevisionBudget(entree.getKey(), new RepartitionBudget(entree.getValue().stream()
                    .map(ligne -> (BigDecimal) ligne[6]).toList()), new Acte(new Acteur((String) premiere[1]), (Instant) premiere[2]),
                    approbation);
        }).toList();
    }

    /** Vue de liste d'un budget chargé (le nom du site est ajouté par l'application). */
    public static BudgetVue vue(Budget budget) {
        Budget.Affectation affectation = budget.affectation();
        return new BudgetVue(budget.id().valeur(), new BudgetVue.Lieu(affectation.site().valeur(), "", affectation.prestataire().id().valeur(),
                affectation.prestataire().nom(), affectation.periode()), affectation.exercice().annee(), budget.etat().name(),
                new BudgetVue.Revisions(budget.courante().numero(), budget.approuvee().map(Budget.RevisionBudget::numero)),
                budget.courante().montants().annuel(), affectation.devise().code(), budget.revision().version().numero());
    }

    public static BudgetDetailVue detail(Budget budget) {
        return new BudgetDetailVue(vue(budget), budget.courante().montants().mois(),
                budget.approuvee().map(revision -> revision.montants().mois()),
                budget.revisions().reversed().stream().map(revision -> new BudgetDetailVue.RevisionBudgetVue(revision.numero(),
                        revision.montants().annuel(), revision.saisie().par().sujet(), revision.saisie().le(),
                        revision.approbation().map(acte -> acte.par().sujet()), revision.approbation().map(Acte::le))).toList());
    }
}
