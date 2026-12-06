package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.Objects;

/**
 * Colonne d'un gabarit de reprise : son nom dans l'en-tête fr-CA (qui fait foi et désigne la colonne dans le rapport), dans
 * l'en-tête en-CA, et si elle est obligatoire sur chaque ligne.
 */
public record ColonneRepriseVue(String nomFr, String nomEn, boolean estObligatoire) {

    public ColonneRepriseVue {
        Objects.requireNonNull(nomFr, "nomFr");
        Objects.requireNonNull(nomEn, "nomEn");
    }
}
