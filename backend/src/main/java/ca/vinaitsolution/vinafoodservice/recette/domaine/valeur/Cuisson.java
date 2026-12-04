package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/** Cuisson d'une version (EF-03) : mode, temps de préparation et de cuisson, température ; chacun facultatif. */
public record Cuisson(Optional<ModeCuissonId> mode, Optional<Duree> tempsPreparation, Optional<Duree> tempsCuisson,
                      Optional<Temperature> temperature) {

    public static final Cuisson NON_PRECISEE = new Cuisson(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty());

    public Cuisson {
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(tempsPreparation, "tempsPreparation");
        Objects.requireNonNull(tempsCuisson, "tempsCuisson");
        Objects.requireNonNull(temperature, "temperature");
    }
}
