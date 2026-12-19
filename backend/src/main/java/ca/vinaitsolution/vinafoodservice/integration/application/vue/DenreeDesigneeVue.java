package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Denrée du tenant que désigne un article comptable (VF-41) ; le catalogue en reste propriétaire et dit si elle existe. */
public record DenreeDesigneeVue(UUID id) {

    public DenreeDesigneeVue {
        Objects.requireNonNull(id, "id");
    }
}
