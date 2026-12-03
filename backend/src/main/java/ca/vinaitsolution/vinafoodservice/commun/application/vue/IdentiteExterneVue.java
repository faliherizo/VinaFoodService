package ca.vinaitsolution.vinafoodservice.commun.application.vue;

import java.util.Objects;

/** Identité prouvée par le fournisseur d'un tenant : émetteur vérifié et identifiant immuable de la personne chez lui (ADR 0036). */
public record IdentiteExterneVue(String emetteur, String sujet) {

    public IdentiteExterneVue {
        Objects.requireNonNull(emetteur, "emetteur");
        Objects.requireNonNull(sujet, "sujet");
    }

    /** L'identifiant externe est une donnée personnelle : jamais dans un journal. */
    @Override
    public String toString() {
        return "IdentiteExterneVue[***]";
    }
}
