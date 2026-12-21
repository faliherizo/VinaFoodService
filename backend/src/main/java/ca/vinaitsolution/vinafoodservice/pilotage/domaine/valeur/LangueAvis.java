package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;

/** Langue du courriel des avis d'une personne (VF-59, ADR 0186) : langues de la plateforme, fr-CA par défaut. */
public enum LangueAvis {
    FR_CA("fr-CA"),
    EN_CA("en-CA");

    public static final LangueAvis DEFAUT = FR_CA;

    private final String etiquette;

    LangueAvis(String etiquette) {
        this.etiquette = etiquette;
    }

    /** Étiquette BCP 47 ({@code fr-CA}, {@code en-CA}). */
    public String etiquette() {
        return etiquette;
    }

    /** Langue de cette étiquette ; vide pour une langue que la plateforme ne parle pas. */
    public static Optional<LangueAvis> parEtiquette(String etiquette) {
        return Arrays.stream(values()).filter(langue -> langue.etiquette.equals(etiquette)).findFirst();
    }
}
