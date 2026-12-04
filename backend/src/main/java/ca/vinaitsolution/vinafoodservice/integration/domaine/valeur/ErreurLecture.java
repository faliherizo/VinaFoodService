package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/** Erreur d'une ligne lue : la colonne fautive (absente quand c'est la ligne entière) et un code stable, jamais la valeur. */
public record ErreurLecture(Optional<String> colonne, String code) {

    public ErreurLecture {
        Objects.requireNonNull(colonne, "colonne");
        Objects.requireNonNull(code, "code");
    }
}
