package ca.vinaitsolution.vinafoodservice.incident.domaine.valeur;

import java.time.Duration;
import java.util.Objects;

/** Seuil de démasquages d'un acteur dans une fenêtre glissante (ST-12 a, règle 1) : 1 à 1 000, fenêtre de 1 minute à 24 heures. */
public record SeuilsDetection(int seuil, Duration fenetre) {

    public static final int SEUIL_MAXIMUM = 1000;
    public static final Duration FENETRE_MINIMALE = Duration.ofMinutes(1);
    public static final Duration FENETRE_MAXIMALE = Duration.ofHours(24);

    public SeuilsDetection {
        Objects.requireNonNull(fenetre, "fenetre");
        if (!seuilAdmis(seuil) || !fenetreAdmise(fenetre)) {
            throw new IllegalArgumentException("seuils hors bornes");
        }
    }

    public static boolean seuilAdmis(int seuil) {
        return seuil >= 1 && seuil <= SEUIL_MAXIMUM;
    }

    public static boolean fenetreAdmise(Duration fenetre) {
        return fenetre.compareTo(FENETRE_MINIMALE) >= 0 && fenetre.compareTo(FENETRE_MAXIMALE) <= 0;
    }
}
