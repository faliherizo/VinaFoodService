package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetDetailVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.BudgetVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeService;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrestataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.RepartitionBudget;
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

/** Lignes natives des budgets → agrégat {@link Budget} et vues de lecture. */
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
