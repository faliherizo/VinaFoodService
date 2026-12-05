package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Valeur d'un référentiel du tenant vue du menu (type de repas, famille, type de plat) ; seules celles en vigueur se choisissent. */
public record ReferenceMenuVue(UUID id, String code, Map<String, String> libelles, boolean estEnVigueur) {

    public ReferenceMenuVue {
        Objects.requireNonNull(id, "id");
        libelles = Map.copyOf(libelles);
    }
}
