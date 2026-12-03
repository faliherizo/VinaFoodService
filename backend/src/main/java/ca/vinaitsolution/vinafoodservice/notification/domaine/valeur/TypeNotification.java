package ca.vinaitsolution.vinafoodservice.notification.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;

/** Types de notification (MT-08 a, règle 1) : stratégies du code, chacune avec la vue de l'application vers laquelle elle mène. */
public enum TypeNotification {
    ALERTE_PORTEUR("/alertes"),
    MESSAGE_EN_EXCEPTION("/administration/integration"),
    /** Événement de sécurité détecté (ST-12 a) : signalement immédiat de CT-10.15.04 b. */
    EVENEMENT_SECURITE("/administration/securite"),
    /** Complication saisie d'un formulaire désigné par le tenant (ST-23, ADR 0035) : mène au rapport des événements. */
    COMPLICATION("/analytique/evenements");

    private final String chemin;

    TypeNotification(String chemin) {
        this.chemin = chemin;
    }

    public String chemin() {
        return chemin;
    }

    public static Optional<TypeNotification> parNom(String nom) {
        return Arrays.stream(values()).filter(type -> type.name().equals(nom)).findFirst();
    }
}
