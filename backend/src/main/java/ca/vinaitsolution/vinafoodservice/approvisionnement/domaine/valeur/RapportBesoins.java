package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Besoins d'un site sur une période, expliqués (EF-36, ADR 0104) : la règle de répartition des portions entre les choix d'un repas,
 * les besoins par denrée et leurs contributions, puis ce qui manque — jours sans menu approuvé, repas servis sans présence prévue,
 * recettes sans version active, ingrédients inconvertibles.
 */
public record RapportBesoins(PeriodeBesoins periode, String repartition, List<Besoin> besoins, Lacunes lacunes) {

    /** Ce que le calcul n'a pas pu compter, nommé. */
    public record Lacunes(List<LocalDate> joursSansMenu, List<RepasDate> repasSansPrevision, Set<RecetteId> recettesIntrouvables,
                          List<IngredientInconvertible> ingredientsInconvertibles) {

        public Lacunes {
            joursSansMenu = List.copyOf(joursSansMenu);
            repasSansPrevision = List.copyOf(repasSansPrevision);
            recettesIntrouvables = Set.copyOf(recettesIntrouvables);
            ingredientsInconvertibles = List.copyOf(ingredientsInconvertibles);
        }
    }

    public RapportBesoins {
        Objects.requireNonNull(periode, "periode");
        Objects.requireNonNull(repartition, "repartition");
        besoins = List.copyOf(besoins);
        Objects.requireNonNull(lacunes, "lacunes");
    }
}
