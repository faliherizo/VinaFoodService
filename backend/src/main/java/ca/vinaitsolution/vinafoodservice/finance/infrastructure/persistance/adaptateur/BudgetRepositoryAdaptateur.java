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
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.sql.BudgetsSql;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Budgets (Hibernate, requêtes natives ; ADR 0009) dans la portée du tenant : en-tête inséré une fois par site et exercice (sinon
 * {@link BudgetDejaSaisi}), révisions et montants en ajout seul, approbation consignée sur la révision ; version écrite sur la version
 * lue (ADR 0040) : 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class BudgetRepositoryAdaptateur implements BudgetRepository {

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
        int ecrites = entites.createNativeQuery(BudgetsSql.INSERTION_BUDGET).setParameter("locataire", budget.locataire().valeur())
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
        entites.createNativeQuery(BudgetsSql.INSERTION_REVISION).setParameter("locataire", budget.locataire().valeur())
                .setParameter("budget", budget.id().valeur()).setParameter("numero", revision.numero())
                .setParameter("annuel", revision.montants().annuel()).setParameter("par", revision.saisie().par().sujet())
                .setParameter("le", revision.saisie().le())
                .setParameter("approuveePar", revision.approbation().map(acte -> acte.par().sujet()).orElse(null))
                .setParameter("approuveeLe", revision.approbation().map(Acte::le).orElse(null)).executeUpdate();
        List<BigDecimal> mois = revision.montants().mois();
        for (int rang = 0; rang < mois.size(); rang++) {
            entites.createNativeQuery(BudgetsSql.INSERTION_MONTANT).setParameter("locataire", budget.locataire().valeur())
                    .setParameter("budget", budget.id().valeur()).setParameter("revision", revision.numero())
                    .setParameter("mois", rang + 1).setParameter("montant", mois.get(rang)).executeUpdate();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Budget> charger(LocataireId locataire, BudgetId budget) {
        portee.appliquer(locataire);
        List<?> entetes = entites.createNativeQuery(BudgetsSql.BUDGET).setParameter("locataire", locataire.valeur())
                .setParameter("id", budget.valeur()).getResultList();
        if (entetes.isEmpty()) {
            return Optional.empty();
        }
        List<?> revisions = entites.createNativeQuery(BudgetsSql.REVISIONS).setParameter("locataire", locataire.valeur())
                .setParameter("budget", budget.valeur()).getResultList();
        return Optional.of(BudgetsPersistanceMappeur.budget(locataire, (Object[]) entetes.getFirst(),
                revisions.stream().map(Object[].class::cast).toList()));
    }

    @Override
    @Transactional
    public void enregistrer(Budget budget, VersionAgregat versionLue) {
        portee.appliquer(budget.locataire());
        Revision revision = budget.revision();
        int ecrites = entites.createNativeQuery(BudgetsSql.MISE_A_JOUR_BUDGET).setParameter("revision", budget.courante().numero())
                .setParameter("version", revision.version().numero()).setParameter("par", revision.auteur().orElseThrow().sujet())
                .setParameter("le", revision.le()).setParameter("locataire", budget.locataire().valeur())
                .setParameter("id", budget.id().valeur()).setParameter("versionLue", versionLue.numero()).executeUpdate();
        if (ecrites == 0) {
            entites.clear();
            throw charger(budget.locataire(), budget.id()).map(Budget::revision).orElse(revision).concurrente();
        }
        int enregistrees = ((Number) entites.createNativeQuery(BudgetsSql.NUMEROS_REVISIONS)
                .setParameter("locataire", budget.locataire().valeur()).setParameter("budget", budget.id().valeur())
                .getSingleResult()).intValue();
        budget.revisions().stream().filter(nouvelle -> nouvelle.numero() > enregistrees).forEach(nouvelle -> inserer(budget, nouvelle));
        Budget.RevisionBudget courante = budget.courante();
        courante.approbation().ifPresent(acte -> entites.createNativeQuery(BudgetsSql.APPROBATION_REVISION)
                .setParameter("par", acte.par().sujet()).setParameter("le", acte.le())
                .setParameter("locataire", budget.locataire().valeur()).setParameter("budget", budget.id().valeur())
                .setParameter("numero", courante.numero()).executeUpdate());
    }
}
