package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Denrée en stock au site qu'on peut inscrire en lot sur la tablette (VF-40) : nom et unité principale. */
public record DenreeLotHorsLigneVue(UUID denreeId, String nom, UUID uniteId) {

    public DenreeLotHorsLigneVue {
        Objects.requireNonNull(denreeId, "denreeId");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(uniteId, "uniteId");
    }
}
