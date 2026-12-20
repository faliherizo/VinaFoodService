package ca.vinaitsolution.vinafoodservice.finance.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceTaux;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxApplique;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TauxChangeId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Taux de change daté du tenant (EF-51 ; ADR 0172) : une unité d'une devise étrangère vaut {@code taux} unités de la devise de tenue,
 * à partir de sa date d'effet. Référentiel en ajout seul : un taux corrigé est un nouvel ajout, le dernier fait foi pour la même date.
 */
public record TauxChange(TauxChangeId id, LocataireId locataire, Devise devise, LocalDate dateEffet, BigDecimal taux, Origine origine) {

    public static final String DEVISE_TENUE = "finance.taux.devise-tenue";
    public static final String DATE_REQUISE = "finance.taux.date-requise";
    public static final String TAUX_INVALIDE = "finance.taux.taux-invalide";
    public static final int DECIMALES_MAX = 10;
    public static final BigDecimal TAUX_MAX = new BigDecimal("1000000");

    /** Source du taux et acte de son ajout. */
    public record Origine(SourceTaux source, Acte ajout) {

        public Origine {
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(ajout, "ajout");
        }
    }

    /** Valeurs saisies, toutes facultatives pour que chaque erreur soit rendue par champ. */
    public record Saisie(Optional<String> devise, Optional<LocalDate> dateEffet, Optional<BigDecimal> taux) {

        public Saisie {
            Objects.requireNonNull(devise, "devise");
            Objects.requireNonNull(dateEffet, "dateEffet");
            Objects.requireNonNull(taux, "taux");
        }
    }

    public TauxChange {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(devise, "devise");
        Objects.requireNonNull(dateEffet, "dateEffet");
        Objects.requireNonNull(taux, "taux");
        Objects.requireNonNull(origine, "origine");
    }

    /**
     * Taux saisi : devise ISO 4217 autre que la devise de tenue, date d'effet, taux strictement positif d'au plus
     * {@value #DECIMALES_MAX} décimales et 1 000 000. Toutes les erreurs ensemble.
     *
     * @throws ValidationEchouee sur {@code devise}, {@code dateEffet} ou {@code taux}
     */
    public static TauxChange ajouter(TauxChangeId id, LocataireId locataire, Saisie saisie, Contexte contexte) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        Optional<Devise> devise = devise(saisie.devise(), contexte.tenue(), erreurs);
        if (saisie.dateEffet().isEmpty()) {
            erreurs.add(new ErreurChamp("dateEffet", DATE_REQUISE));
        }
        Optional<BigDecimal> taux = saisie.taux().filter(TauxChange::estTauxValide);
        if (taux.isEmpty()) {
            erreurs.add(new ErreurChamp("taux", TAUX_INVALIDE));
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        return new TauxChange(id, locataire, devise.orElseThrow(), saisie.dateEffet().orElseThrow(), taux.orElseThrow(),
                new Origine(contexte.source(), contexte.par()));
    }

    /** Devise de tenue du tenant, source du taux et qui l'ajoute. */
    public record Contexte(Devise tenue, SourceTaux source, Acte par) {

        public Contexte {
            Objects.requireNonNull(tenue, "tenue");
            Objects.requireNonNull(source, "source");
            Objects.requireNonNull(par, "par");
        }
    }

    private static Optional<Devise> devise(Optional<String> code, Devise tenue, List<ErreurChamp> erreurs) {
        try {
            Devise devise = new Devise(code.orElse(null));
            if (devise.equals(tenue)) {
                erreurs.add(new ErreurChamp("devise", DEVISE_TENUE));
                return Optional.empty();
            }
            return Optional.of(devise);
        } catch (ValidationEchouee erreur) {
            erreurs.addAll(erreur.erreurs());
            return Optional.empty();
        }
    }

    /** Strictement positif, au plus 1 000 000 et {@value #DECIMALES_MAX} décimales. */
    public static boolean estTauxValide(BigDecimal taux) {
        return taux.signum() > 0 && taux.compareTo(TAUX_MAX) <= 0 && taux.stripTrailingZeros().scale() <= DECIMALES_MAX;
    }

    /**
     * Taux en vigueur pour cette devise à ce jour parmi les candidats : la date d'effet la plus récente qui ne dépasse pas le jour ; à
     * date égale, le dernier ajouté. Vide si aucun n'est en vigueur.
     */
    public static Optional<TauxChange> enVigueur(List<TauxChange> candidats, Devise devise, LocalDate jour) {
        return candidats.stream().filter(taux -> taux.devise().equals(devise) && !taux.dateEffet().isAfter(jour))
                .max(Comparator.comparing(TauxChange::dateEffet).thenComparing(taux -> taux.origine().ajout().le()));
    }

    /** Ce taux appliqué à une pièce, vers la devise de tenue. */
    public TauxApplique vers(Devise tenue) {
        return new TauxApplique(devise, tenue, dateEffet, taux);
    }
}
