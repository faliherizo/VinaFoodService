package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.List;
import java.util.Objects;

/** Allergène d'une recette, calculé à partir de ses ingrédients (EF-03, ADR 0113), avec les denrées qui l'apportent. */
public record AllergeneCalcule(AllergeneId allergene, PresenceAllergene presence, List<DenreeId> denrees) {

    public AllergeneCalcule {
        Objects.requireNonNull(allergene, "allergene");
        Objects.requireNonNull(presence, "presence");
        denrees = List.copyOf(denrees);
    }
}
