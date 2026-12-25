package ca.vinaitsolution.vinafoodservice.notification.application.vue;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Avis référencé passé en échec définitif (VF-92) : son type, l'objet annoncé, son rang (numéro d'avenant d'un bon) et l'instant de
 * l'échec. Aucune adresse.
 */
public record AvisEnEchecVue(String type, UUID reference, int rang, Instant le) {

    public AvisEnEchecVue {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(reference, "reference");
        Objects.requireNonNull(le, "le");
    }
}
