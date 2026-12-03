package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/** Algorithme choisi parmi les politiques du logiciel et son paramètre éventuel (ex. motif). Vérifiée à la création du type. */
public record RegleValidation(String algorithme, Optional<String> parametre) {

    public RegleValidation {
        Objects.requireNonNull(algorithme, "algorithme");
        Objects.requireNonNull(parametre, "parametre");
    }
}
