package ca.vinaitsolution.vinafoodservice.finance.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ApprobationBudgetParLAuteur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.TransitionBudgetInvalide;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.BudgetId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PeriodeService;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrestataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.RepartitionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Budget d'un site pour un exercice, servi par un prestataire pendant sa période de service (EF-51, EF-52 ; ADR 0159, 0173). Chaque saisie ajoute une révision (montants
 * mois par mois, auteur) en brouillon, jamais modifiée ; une autre personne que son auteur approuve la révision courante. La
 * consommation se mesure toujours contre la dernière révision approuvée. Chaque changement succède à la version lue (ADR 0040).
 */
public final class Budget {

    private final BudgetId id;
    private final LocataireId locataire;
    private final Affectation affectation;
    private List<RevisionBudget> revisions;
    private Revision revision;

    /**
     * Site, prestataire qui le dessert (et son nom à la saisie), exercice, devise et période de service dans l'exercice (ADR 0173) : le
     * budget ne mesure que les jours de sa période.
     */
    public record Affectation(SiteId site, Prestataire prestataire, Exercice exercice, Devise devise, PeriodeService periode) {

        public Affectation {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(prestataire, "prestataire");
            Objects.requireNonNull(exercice, "exercice");
            Objects.requireNonNull(devise, "devise");
            Objects.requireNonNull(periode, "periode");
            if (!exercice.contient(periode.du()) || !exercice.contient(periode.au())) {
                throw new IllegalArgumentException("période hors de l'exercice");
            }
        }

        /**
         * Un mois que la période ne touche pas vaut 0.
         *
         * @throws ValidationEchouee sur chaque {@code montants[i]} fautif
         */
        void verifier(RepartitionBudget montants) {
            List<ErreurChamp> erreurs = montants.horsPeriode(exercice, periode);
            if (!erreurs.isEmpty()) {
                throw new ValidationEchouee(erreurs);
            }
        }
    }

    /** Prestataire et son nom tel qu'à la saisie. */
    public record Prestataire(PrestataireId id, String nom) {

        public Prestataire {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(nom, "nom");
        }
    }

    /** Révision : numéro (à partir de 1), montants, saisie et approbation. Figée, sauf son approbation. */
    public record RevisionBudget(int numero, RepartitionBudget montants, Acte saisie, Optional<Acte> approbation) {

        public RevisionBudget {
            Objects.requireNonNull(montants, "montants");
            Objects.requireNonNull(saisie, "saisie");
            Objects.requireNonNull(approbation, "approbation");
            if (numero < 1) {
                throw new IllegalArgumentException("numéro de révision");
            }
        }

        public boolean estApprouvee() {
            return approbation.isPresent();
        }
    }

    /** Identifiant, tenant, affectation, révisions (au moins une, numérotées dans l'ordre) et version courante. */
    public Budget(Identite identite, Affectation affectation, List<RevisionBudget> revisions, Revision revision) {
        this.id = identite.id();
        this.locataire = identite.locataire();
        this.affectation = Objects.requireNonNull(affectation, "affectation");
        if (revisions.isEmpty()) {
            throw new IllegalArgumentException("un budget a au moins une révision");
        }
        this.revisions = List.copyOf(revisions);
        this.revision = Objects.requireNonNull(revision, "revision");
    }

    /** Identifiant du budget et tenant. */
    public record Identite(BudgetId id, LocataireId locataire) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
        }
    }

    /**
     * Nouveau budget, révision 1 en brouillon, version 0.
     *
     * @throws ValidationEchouee si un mois hors de la période de service n'est pas nul
     */
    public static Budget saisir(Identite identite, Affectation affectation, RepartitionBudget montants, Acte par) {
        affectation.verifier(montants);
        return new Budget(identite, affectation, List.of(new RevisionBudget(1, montants, par, Optional.empty())),
                Revision.initiale(par.par(), par.le()));
    }

    /**
     * Nouvelle révision en brouillon de ces montants ; la révision approuvée reste celle qui mesure la consommation.
     *
     * @throws ValidationEchouee si un mois hors de la période de service n'est pas nul
     */
    public void reviser(RepartitionBudget montants, Modification modification) {
        affectation.verifier(montants);
        Revision suivante = revision.succeder(modification);
        List<RevisionBudget> toutes = new ArrayList<>(revisions);
        toutes.add(new RevisionBudget(courante().numero() + 1, montants, new Acte(modification.auteur(), modification.le()),
                Optional.empty()));
        revisions = List.copyOf(toutes);
        revision = suivante;
    }

    /**
     * Approuve la révision courante.
     *
     * @throws TransitionBudgetInvalide     si elle est déjà approuvée
     * @throws ApprobationBudgetParLAuteur si son auteur l'approuve
     */
    public void approuver(Modification modification) {
        Revision suivante = revision.succeder(modification);
        RevisionBudget courante = courante();
        if (courante.estApprouvee()) {
            throw new TransitionBudgetInvalide();
        }
        if (courante.saisie().par().equals(modification.auteur())) {
            throw new ApprobationBudgetParLAuteur();
        }
        List<RevisionBudget> toutes = new ArrayList<>(revisions.subList(0, revisions.size() - 1));
        toutes.add(new RevisionBudget(courante.numero(), courante.montants(), courante.saisie(),
                Optional.of(new Acte(modification.auteur(), modification.le()))));
        revisions = List.copyOf(toutes);
        revision = suivante;
    }

    public RevisionBudget courante() {
        return revisions.getLast();
    }

    public EtatBudget etat() {
        return courante().estApprouvee() ? EtatBudget.APPROUVE : EtatBudget.BROUILLON;
    }

    /** Dernière révision approuvée, qui mesure la consommation ; vide tant qu'aucune ne l'est. */
    public Optional<RevisionBudget> approuvee() {
        return revisions.reversed().stream().filter(RevisionBudget::estApprouvee).findFirst();
    }

    public BudgetId id() {
        return id;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public Affectation affectation() {
        return affectation;
    }

    public List<RevisionBudget> revisions() {
        return revisions;
    }

    public Revision revision() {
        return revision;
    }
}
