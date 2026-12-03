package ca.vinaitsolution.vinafoodservice.commun.domaine.valeur;

import java.util.Objects;

/** Personne authentifiée qui agit, désignée par le sujet stable de son fournisseur d'identité (jamais son nom). */
public record Acteur(String sujet) {

    public Acteur {
        Objects.requireNonNull(sujet, "sujet");
        if (sujet.isBlank()) {
            throw new IllegalArgumentException("Sujet vide");
        }
    }
}
