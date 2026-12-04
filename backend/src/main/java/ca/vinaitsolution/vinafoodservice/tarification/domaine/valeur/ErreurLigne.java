package ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur;

import java.util.Objects;
import java.util.Optional;

/** Erreur d'une ligne de liste de prix : la colonne en cause (absente : la ligne entière) et un code stable. */
public record ErreurLigne(Optional<String> colonne, String code) {

    public ErreurLigne {
        Objects.requireNonNull(colonne, "colonne");
        Objects.requireNonNull(code, "code");
    }
}
