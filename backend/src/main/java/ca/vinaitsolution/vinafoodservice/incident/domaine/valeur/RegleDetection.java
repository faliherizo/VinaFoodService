package ca.vinaitsolution.vinafoodservice.incident.domaine.valeur;

import java.time.Duration;
import java.util.Objects;

/**
 * Règle de détection d'un genre d'activité (ADR 0196) : un événement s'ouvre au-delà de {@code seuil} entrées d'un même sujet dans
 * la fenêtre glissante. Seuil de 1 à 1 000, fenêtre de 1 minute à 24 heures.
 */
public record RegleDetection(int seuil, Duration fenetre) {

    public static final int SEUIL_MAXIMUM = 1000;
    public static final Duration FENETRE_MINIMALE = Duration.ofMinutes(1);
    public static final Duration FENETRE_MAXIMALE = Duration.ofHours(24);

    public RegleDetection {
        Objects.requireNonNull(fenetre, "fenetre");
        if (!seuilAdmis(seuil) || !fenetreAdmise(fenetre)) {
            throw new IllegalArgumentException("règle hors bornes");
        }
    }

    public static boolean seuilAdmis(int seuil) {
        return seuil >= 1 && seuil <= SEUIL_MAXIMUM;
    }

    public static boolean fenetreAdmise(Duration fenetre) {
        return fenetre.compareTo(FENETRE_MINIMALE) >= 0 && fenetre.compareTo(FENETRE_MAXIMALE) <= 0;
    }

    /** Le nombre constaté dépasse-t-il le seuil ? */
    public boolean estDepassee(long constate) {
        return constate > seuil;
    }
}
