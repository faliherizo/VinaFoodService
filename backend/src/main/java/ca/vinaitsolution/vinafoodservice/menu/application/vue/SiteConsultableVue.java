package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.time.ZoneId;
import java.util.Objects;
import java.util.UUID;

/** Site vu du menu du jour (VF-42) : nom, fuseau (le jour courant est celui du site) et ouverture aujourd'hui. */
public record SiteConsultableVue(UUID id, String nom, ZoneId fuseau, boolean estOuvert) {

    public SiteConsultableVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(fuseau, "fuseau");
    }
}
