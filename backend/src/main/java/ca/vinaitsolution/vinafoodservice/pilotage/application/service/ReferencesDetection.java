package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Références d'une détection (VF-34b, ADR 0163) : les libellés des types de repas, lus au plus une fois par lecture composée quel que
 * soit le nombre de détecteurs et de sites. La mémoire ne vit que le temps d'une détection, pour un seul tenant : jamais partagée
 * entre requêtes ni entre tenants. Mutable par construction (lecture paresseuse) ; une détection s'exécute sur un seul fil.
 */
public final class ReferencesDetection {

    private final Supplier<Map<UUID, String>> lecture;
    private Map<UUID, String> libelles;

    public ReferencesDetection(Supplier<Map<UUID, String>> lecture) {
        this.lecture = Objects.requireNonNull(lecture, "lecture");
    }

    /** Libellés des types de repas du tenant (fr-CA de référence), lus à la première demande. */
    public Map<UUID, String> libelles() {
        if (libelles == null) {
            libelles = Map.copyOf(lecture.get());
        }
        return libelles;
    }
}
