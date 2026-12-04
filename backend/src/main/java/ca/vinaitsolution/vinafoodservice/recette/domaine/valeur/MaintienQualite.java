package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/** Maintien de la qualité après cuisson (EF-03) : consigne, température et durée maximale de maintien ; chacun facultatif. */
public record MaintienQualite(Optional<Consigne> consigne, Optional<Temperature> temperature, Optional<Duree> dureeMaximale) {

    public static final MaintienQualite NON_PRECISE = new MaintienQualite(Optional.empty(), Optional.empty(), Optional.empty());

    public MaintienQualite {
        Objects.requireNonNull(consigne, "consigne");
        Objects.requireNonNull(temperature, "temperature");
        Objects.requireNonNull(dureeMaximale, "dureeMaximale");
    }
}
