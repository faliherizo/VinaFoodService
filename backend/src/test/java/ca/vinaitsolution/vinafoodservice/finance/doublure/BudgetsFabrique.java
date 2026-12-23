package ca.vinaitsolution.vinafoodservice.finance.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.PartBudget;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresEcritures;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Budget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Ecriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EcritureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeService;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrestataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.RepartitionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Budgets et écritures fictifs des tests des budgets (VF-22). */
public final class BudgetsFabrique {

    public static final Exercice EXERCICE = new Exercice(2026);
    public static final Acteur AUTEUR = new Acteur("gestion-contrats");
    public static final Acteur APPROBATEUR = new Acteur("conseiller");

    private BudgetsFabrique() {
    }

    /** Critères des écritures sur le site entier, toutes attributions comprises (lecture du donneur d'ordre). */
    public static CriteresEcritures ecrituresDuSiteEntier(Exercice exercice, Optional<SiteId> site, Optional<NatureEcriture> nature,
                                                          Optional<Set<SiteId>> portee) {
        return new CriteresEcritures(exercice, site, nature, portee, new PartBudget.SiteEntier());
    }

    /** Douze mois du même montant. */
    public static RepartitionBudget mensuel(String montant) {
        return new RepartitionBudget(Collections.nCopies(RepartitionBudget.MOIS, new BigDecimal(montant)));
    }

    /** Six premiers mois à {@code premier}, six derniers à {@code second} : le budget d'un prestataire sur un semestre (VF-45). */
    public static RepartitionBudget semestres(String premier, String second) {
        List<BigDecimal> mois = new ArrayList<>(Collections.nCopies(RepartitionBudget.MOIS / 2, new BigDecimal(premier)));
        mois.addAll(Collections.nCopies(RepartitionBudget.MOIS / 2, new BigDecimal(second)));
        return new RepartitionBudget(mois);
    }

    /** Douze saisies du même montant. */
    public static List<Optional<BigDecimal>> saisies(String montant) {
        return Collections.nCopies(RepartitionBudget.MOIS, Optional.of(new BigDecimal(montant)));
    }

    /** Prestataire des budgets fabriqués : deux budgets d'un même site et exercice sont donc des doublons. */
    public static final PrestataireId PRESTATAIRE = new PrestataireId(UUID.fromString("00000000-0000-0000-0000-00000000b0b0"));

    public static Budget.Affectation affectation(SiteId site) {
        return new Budget.Affectation(site, new Budget.Prestataire(PRESTATAIRE, "Cuisine boréale"), EXERCICE,
                Devise.CAD, PeriodeService.exercice(EXERCICE));
    }

    /** Budget 2026 en brouillon, révision 1 de 10 000 $ par mois, saisie par {@link #AUTEUR}. */
    public static Budget brouillon(LocataireId locataire, SiteId site) {
        return Budget.saisir(new Budget.Identite(new BudgetId(UUID.randomUUID()), locataire), affectation(site), mensuel("10000"),
                new Acte(AUTEUR, FinanceFabrique.LE));
    }

    /** Budget 2026 approuvé par {@link #APPROBATEUR} (version 1). */
    public static Budget approuve(LocataireId locataire, SiteId site) {
        Budget budget = brouillon(locataire, site);
        budget.approuver(FinanceFabrique.modification(0, APPROBATEUR));
        return budget;
    }

    /** Budget approuvé par {@link #APPROBATEUR} sur cette affectation et ces montants (VF-45). */
    public static Budget approuve(LocataireId locataire, Budget.Affectation affectation, RepartitionBudget montants) {
        Budget budget = Budget.saisir(new Budget.Identite(new BudgetId(UUID.randomUUID()), locataire), affectation, montants,
                new Acte(AUTEUR, FinanceFabrique.LE));
        budget.approuver(FinanceFabrique.modification(0, APPROBATEUR));
        return budget;
    }

    /** Écriture d'un fait de la source et de la nature données, sans rattachement. */
    public static Ecriture ecriture(LocataireId locataire, SiteId site, NatureEcriture nature, String montant) {
        return ecriture(locataire, new Ecriture.Imputation(site, LocalDate.of(2026, 3, 2)), nature, montant);
    }

    public static Ecriture ecriture(LocataireId locataire, Ecriture.Imputation imputation, NatureEcriture nature, String montant) {
        UUID fait = UUID.randomUUID();
        return new Ecriture(new EcritureId(UUID.randomUUID()), locataire, imputation,
                new Ecriture.Mouvement(nature, new BigDecimal(montant), Devise.CAD),
                new Ecriture.Origine(SourceEcriture.COMMANDE, fait, "C-2026-0001", Ecriture.Rattachement.AUCUN),
                new Acte(new Acteur("finance.imputation"), FinanceFabrique.LE));
    }

    /** Écriture rattachée à une commande et, s'il y a lieu, à une facture. */
    public static Ecriture achat(LocataireId locataire, SiteId site, Achat achat) {
        return new Ecriture(new EcritureId(UUID.randomUUID()), locataire, new Ecriture.Imputation(site, LocalDate.of(2026, 3, 2)),
                new Ecriture.Mouvement(achat.nature(), new BigDecimal(achat.montant()), Devise.CAD),
                new Ecriture.Origine(achat.source(), UUID.randomUUID(), "F-2026-0001",
                        new Ecriture.Rattachement(Optional.of(achat.commande()), achat.facture())), new Acte(new Acteur("finance.imputation"),
                FinanceFabrique.LE));
    }

    /** Fait d'achat : source, nature, montant, commande et facture. */
    public record Achat(SourceEcriture source, NatureEcriture nature, String montant, UUID commande, Optional<FactureId> facture) {
    }
}
