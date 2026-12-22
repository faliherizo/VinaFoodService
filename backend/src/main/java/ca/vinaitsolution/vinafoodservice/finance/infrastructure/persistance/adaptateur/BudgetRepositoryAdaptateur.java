package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.BudgetDejaSaisi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.BudgetRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur.BudgetsPersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Budgets (HQL, ADR 0189) dans la portée du tenant : en-tête inséré une fois par site, exercice et prestataire ({@code on conflict do
 * nothing} ; sinon {@link BudgetDejaSaisi}), révisions et montants en ajout seul, approbation consignée sur la révision ; version
 * écrite sur la version lue (ADR 0040) : 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class BudgetRepositoryAdaptateur implements BudgetRepository {

    private static final String INSERTION_BUDGET = """
            insert into BudgetJpa (locataireId, id, siteId, prestataireId, prestataireNom, exercice, devise, revisionCourante, version,
                                   modifiePar, modifieLe, periodeDu, periodeAu)
            values (:locataire, :id, :site, :prestataire, :nom, :exercice, :devise, :revision, :version, :par, :le, :du, :au)
            on conflict (locataireId, siteId, exercice, prestataireId) do nothing""";
    private static final String INSERTION_REVISION = """
            insert into RevisionBudgetJpa (locataireId, budgetId, numero, montantAnnuel, saisiePar, saisieLe, approuveePar, approuveeLe)
            values (:locataire, :budget, :numero, :annuel, :par, :le, :approuveePar, :approuveeLe)""";
    private static final String INSERTION_MONTANT = """
            insert into MontantBudgetJpa (locataireId, budgetId, revision, mois, montant)
            values (:locataire, :budget, :revision, :mois, :montant)""";
    /** Suivi d'un budget sur la version lue (ADR 0040) : 0 ligne si une autre écriture l'a dépassée. */
    private static final String MISE_A_JOUR_BUDGET = """
            update BudgetJpa b set b.revisionCourante = :revision, b.version = :version, b.modifiePar = :par, b.modifieLe = :le
            where b.locataireId = :locataire and b.id = :id and b.version = :versionLue""";
    private static final String APPROBATION_REVISION = """
            update RevisionBudgetJpa r set r.approuveePar = :par, r.approuveeLe = :le
            where r.locataireId = :locataire and r.budgetId = :budget and r.numero = :numero and r.approuveeLe is null""";
    private static final String NUMEROS_REVISIONS = """
            select coalesce(max(r.numero), 0) from RevisionBudgetJpa r where r.locataireId = :locataire and r.budgetId = :budget""";
    private static final String BUDGET = """
            select b.id, b.siteId, b.prestataireId, b.prestataireNom, b.exercice, b.devise, b.revisionCourante, b.version,
                   b.modifiePar, b.modifieLe, b.periodeDu, b.periodeAu
            from BudgetJpa b where b.locataireId = :locataire and b.id = :id""";
    private static final String REVISIONS = """
            select r.numero, r.saisiePar, r.saisieLe, r.approuveePar, r.approuveeLe, m.mois, m.montant
            from RevisionBudgetJpa r
            join MontantBudgetJpa m on m.locataireId = r.locataireId and m.budgetId = r.budgetId and m.revision = r.numero
            where r.locataireId = :locataire and r.budgetId = :budget order by r.numero, m.mois""";

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public BudgetRepositoryAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Budget budget) {
        portee.appliquer(budget.locataire());
        Budget.Affectation affectation = budget.affectation();
        Revision revision = budget.revision();
        int ecrites = entites.createQuery(INSERTION_BUDGET).setParameter("locataire", budget.locataire().valeur())
                .setParameter("id", budget.id().valeur()).setParameter("site", affectation.site().valeur())
                .setParameter("prestataire", affectation.prestataire().id().valeur()).setParameter("nom", affectation.prestataire().nom())
                .setParameter("exercice", affectation.exercice().annee()).setParameter("devise", affectation.devise().code())
                .setParameter("revision", budget.courante().numero()).setParameter("version", revision.version().numero())
                .setParameter("par", revision.auteur().orElseThrow().sujet()).setParameter("le", revision.le())
                .setParameter("du", affectation.periode().du()).setParameter("au", affectation.periode().au()).executeUpdate();
        if (ecrites == 0) {
            throw new BudgetDejaSaisi();
        }
        budget.revisions().forEach(nouvelle -> inserer(budget, nouvelle));
    }

    private void inserer(Budget budget, Budget.RevisionBudget revision) {
        entites.createQuery(INSERTION_REVISION).setParameter("locataire", budget.locataire().valeur())
                .setParameter("budget", budget.id().valeur()).setParameter("numero", revision.numero())
                .setParameter("annuel", revision.montants().annuel()).setParameter("par", revision.saisie().par().sujet())
                .setParameter("le", revision.saisie().le())
                .setParameter("approuveePar", revision.approbation().map(acte -> acte.par().sujet()).orElse(null))
                .setParameter("approuveeLe", revision.approbation().map(Acte::le).orElse(null)).executeUpdate();
        List<BigDecimal> mois = revision.montants().mois();
        for (int rang = 0; rang < mois.size(); rang++) {
            entites.createQuery(INSERTION_MONTANT).setParameter("locataire", budget.locataire().valeur())
                    .setParameter("budget", budget.id().valeur()).setParameter("revision", revision.numero())
                    .setParameter("mois", rang + 1).setParameter("montant", mois.get(rang)).executeUpdate();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Budget> charger(LocataireId locataire, BudgetId budget) {
        portee.appliquer(locataire);
        List<Object[]> entetes = entites.createQuery(BUDGET, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("id", budget.valeur()).getResultList();
        if (entetes.isEmpty()) {
            return Optional.empty();
        }
        List<Object[]> revisions = entites.createQuery(REVISIONS, Object[].class).setParameter("locataire", locataire.valeur())
                .setParameter("budget", budget.valeur()).getResultList();
        return Optional.of(BudgetsPersistanceMappeur.budget(locataire, entetes.getFirst(), revisions));
    }

    @Override
    @Transactional
    public void enregistrer(Budget budget, VersionAgregat versionLue) {
        portee.appliquer(budget.locataire());
        Revision revision = budget.revision();
        int ecrites = entites.createQuery(MISE_A_JOUR_BUDGET).setParameter("revision", budget.courante().numero())
                .setParameter("version", revision.version().numero()).setParameter("par", revision.auteur().orElseThrow().sujet())
                .setParameter("le", revision.le()).setParameter("locataire", budget.locataire().valeur())
                .setParameter("id", budget.id().valeur()).setParameter("versionLue", versionLue.numero()).executeUpdate();
        if (ecrites == 0) {
            entites.clear();
            throw charger(budget.locataire(), budget.id()).map(Budget::revision).orElse(revision).concurrente();
        }
        int enregistrees = entites.createQuery(NUMEROS_REVISIONS, Integer.class).setParameter("locataire", budget.locataire().valeur())
                .setParameter("budget", budget.id().valeur()).getSingleResult();
        budget.revisions().stream().filter(nouvelle -> nouvelle.numero() > enregistrees).forEach(nouvelle -> inserer(budget, nouvelle));
        Budget.RevisionBudget courante = budget.courante();
        courante.approbation().ifPresent(acte -> entites.createQuery(APPROBATION_REVISION)
                .setParameter("par", acte.par().sujet()).setParameter("le", acte.le())
                .setParameter("locataire", budget.locataire().valeur()).setParameter("budget", budget.id().valeur())
                .setParameter("numero", courante.numero()).executeUpdate());
    }
}
