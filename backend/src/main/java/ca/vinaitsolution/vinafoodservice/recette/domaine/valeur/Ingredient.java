package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Ingrédient d'une version (EF-03) : une denrée du catalogue, sa quantité pour les portions de base, une précision facultative.
 * Avec des substituts, c'est une **composante substituable** (EF-02) : la denrée prévue ou l'un de ses substituts (au plus
 * {@value #SUBSTITUTS_MAX}, denrées toutes distinctes) se choisit sans créer de recette.
 */
public record Ingredient(DenreeId denree, Quantite quantite, Optional<Precision> precision, List<Substitut> substituts) {

    public static final int SUBSTITUTS_MAX = 10;
    public static final String TROP_DE_SUBSTITUTS = "recette.substituts.trop-nombreux";
    static final String SUBSTITUT_EN_DOUBLE = "recette.substitut.en-double";
    static final String SUBSTITUTION_NON_PREVUE = "recette.substitution.non-prevue";

    public Ingredient {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(precision, "precision");
        substituts = List.copyOf(substituts);
        if (substituts.size() > SUBSTITUTS_MAX) {
            throw ValidationEchouee.surLeChamp("ingredients", TROP_DE_SUBSTITUTS);
        }
        Set<DenreeId> denrees = new HashSet<>();
        denrees.add(denree);
        substituts.forEach(substitut -> denrees.add(substitut.denree()));
        if (denrees.size() <= substituts.size()) {
            throw ValidationEchouee.surLeChamp("ingredients", SUBSTITUT_EN_DOUBLE);
        }
    }

    /** Ingrédient à denrée fixe. */
    public Ingredient(DenreeId denree, Quantite quantite, Optional<Precision> precision) {
        this(denree, quantite, precision, List.of());
    }

    public boolean estSubstituable() {
        return !substituts.isEmpty();
    }

    /** Vrai si la composante peut prendre cette denrée : la prévue ou l'un de ses substituts déclarés (EF-02). */
    public boolean admet(DenreeId choix) {
        return choix.equals(denree) || substituts.stream().anyMatch(candidat -> candidat.denree().equals(choix));
    }

    /**
     * Ligne effective quand la composante prend cette denrée : la denrée prévue rend la ligne telle quelle ; un substitut prend sa
     * place avec sa quantité et garde la précision.
     *
     * @throws ValidationEchouee sur {@code substitution} si la denrée n'est ni prévue ni substitut de la ligne
     */
    public Ingredient substituer(DenreeId choix) {
        if (choix.equals(denree)) {
            return this;
        }
        Substitut substitut = substituts.stream().filter(candidat -> candidat.denree().equals(choix)).findFirst()
                .orElseThrow(() -> ValidationEchouee.surLeChamp("substitution", SUBSTITUTION_NON_PREVUE));
        return new Ingredient(substitut.denree(), substitut.quantite(), precision);
    }
}
