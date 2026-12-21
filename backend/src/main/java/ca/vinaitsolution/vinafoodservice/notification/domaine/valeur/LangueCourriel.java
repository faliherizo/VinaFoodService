package ca.vinaitsolution.vinafoodservice.notification.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;

/** Langue d'un courriel adressé à une personne qui l'a choisie (VF-59) ; sans langue, le courriel est bilingue. */
public enum LangueCourriel {
    FR_CA("fr-CA"),
    EN_CA("en-CA");

    private final String etiquette;

    LangueCourriel(String etiquette) {
        this.etiquette = etiquette;
    }

    public String etiquette() {
        return etiquette;
    }

    /** Langue de cette étiquette BCP 47 ; vide pour une langue que la plateforme ne parle pas. */
    public static Optional<LangueCourriel> parEtiquette(String etiquette) {
        return Arrays.stream(values()).filter(langue -> langue.etiquette.equals(etiquette)).findFirst();
    }
}
