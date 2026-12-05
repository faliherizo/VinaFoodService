package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Map;
import java.util.Optional;

/**
 * Choix des composantes substituables pour une lecture (EF-02) : par rang d'ingrédient (1 à
 * {@value ContenuVersion#INGREDIENTS_MAX}), la denrée retenue. Aucun choix : la recette telle que prévue.
 */
public record Substitutions(Map<Integer, DenreeId> parRang) {

    public static final Substitutions AUCUNE = new Substitutions(Map.of());
    static final String RANG_INVALIDE = "recette.substitution.rang-invalide";

    public Substitutions {
        parRang = Map.copyOf(parRang);
        if (parRang.keySet().stream().anyMatch(rang -> rang < 1 || rang > ContenuVersion.INGREDIENTS_MAX)) {
            throw ValidationEchouee.surLeChamp("substitution", RANG_INVALIDE);
        }
    }

    public Optional<DenreeId> pour(int rang) {
        return Optional.ofNullable(parRang.get(rang));
    }

    public boolean estVide() {
        return parRang.isEmpty();
    }
}
