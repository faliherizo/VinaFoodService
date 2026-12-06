package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.util.Objects;

/** Facteur qui explique une violation (ADR 0104) : un code stable (traduit par le client) et sa valeur (identifiant, nombre). */
public record Facteur(String code, String valeur) {

    public Facteur {
        Objects.requireNonNull(code, "code");
        Objects.requireNonNull(valeur, "valeur");
    }
}
