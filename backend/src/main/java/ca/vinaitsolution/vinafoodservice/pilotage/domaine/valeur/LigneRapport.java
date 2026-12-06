package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

/**
 * Ligne arrondie d'un rapport (EF-14, EF-15) : montants au cent, écart et écart relatif (une décimale) à la période A, portions,
 * coûts par portion et attribution de l'écart (EF-16). Les sommes sont exactes jusqu'ici, arrondies une seule fois ; la part due aux
 * prix absorbe l'arrondi, pour que les trois parts somment l'écart affiché.
 */
public record LigneRapport(Valeurs a, Optional<Valeurs> b, Optional<Ecart> ecart, Optional<Attribution> attribution) {

    private static final int CENTS = 2;
    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    /** Montant, portions, coût par portion (vide sans portion) et montant minimal d'une période. */
    public record Valeurs(BigDecimal montant, BigDecimal quantite, Optional<BigDecimal> coutUnitaire, boolean estPartiel) {

        public Valeurs {
            Objects.requireNonNull(montant, "montant");
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(coutUnitaire, "coutUnitaire");
        }

        static Valeurs de(BigDecimal montant, BigDecimal quantite, boolean estPartiel) {
            Optional<BigDecimal> unitaire = quantite.signum() == 0 ? Optional.empty()
                    : Optional.of(montant.divide(quantite, CENTS, RoundingMode.HALF_UP));
            return new Valeurs(arrondi(montant), quantite.stripTrailingZeros(), unitaire, estPartiel);
        }
    }

    /** Écart B − A, et relatif à A en pour cent (vide si A est nul). */
    public record Ecart(BigDecimal montant, Optional<BigDecimal> pourcentage) {

        public Ecart {
            Objects.requireNonNull(montant, "montant");
            Objects.requireNonNull(pourcentage, "pourcentage");
        }
    }

    public LigneRapport {
        Objects.requireNonNull(a, "a");
        Objects.requireNonNull(b, "b");
        Objects.requireNonNull(ecart, "ecart");
        Objects.requireNonNull(attribution, "attribution");
    }

    /**
     * Arrondit une contribution cumulée. Sans période B, ni écart ni attribution ; l'attribution n'existe que pour un rapport
     * attribuable (coût servi).
     */
    public static LigneRapport de(Contribution cumul, boolean comparaison, boolean attribuable) {
        Valeurs a = Valeurs.de(cumul.montants().a(), cumul.quantites().a(), cumul.lacunes().partielA());
        if (!comparaison) {
            return new LigneRapport(a, Optional.empty(), Optional.empty(), Optional.empty());
        }
        Valeurs b = Valeurs.de(cumul.montants().b(), cumul.quantites().b(), cumul.lacunes().partielB());
        BigDecimal ecart = b.montant().subtract(a.montant());
        Optional<BigDecimal> pourcentage = a.montant().signum() == 0 ? Optional.empty()
                : Optional.of(ecart.multiply(CENT).divide(a.montant(), 1, RoundingMode.HALF_UP));
        return new LigneRapport(a, Optional.of(b), Optional.of(new Ecart(ecart, pourcentage)),
                attribuable ? Optional.of(attribution(cumul.attribution(), ecart)) : Optional.empty());
    }

    /** Valeurs de la période affichée : B en comparaison, sinon A. */
    public Valeurs affichee() {
        return b.orElse(a);
    }

    /** Écart du coût par portion affiché à celui d'une référence (la moyenne du rapport, EF-15) ; vide si l'un manque. */
    public Optional<BigDecimal> ecartAuCoutUnitaire(LigneRapport reference) {
        return affichee().coutUnitaire().flatMap(cout -> reference.affichee().coutUnitaire().map(cout::subtract));
    }

    private static Attribution attribution(Attribution exacte, BigDecimal ecart) {
        BigDecimal ingredients = arrondi(exacte.ingredients());
        BigDecimal recettes = arrondi(exacte.recettes());
        return new Attribution(ecart.subtract(ingredients).subtract(recettes), ingredients, recettes);
    }

    private static BigDecimal arrondi(BigDecimal montant) {
        return montant.setScale(CENTS, RoundingMode.HALF_UP);
    }
}
