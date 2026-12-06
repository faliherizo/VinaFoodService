package ca.vinaitsolution.vinafoodservice.traiteur.application.vue;

import java.time.ZoneId;
import java.util.Objects;
import java.util.UUID;

/** Site vu du service de traiteur : nom, fuseau (le moment d'un service est à l'heure du site) et ouverture aujourd'hui. */
public record SiteTraiteurVue(UUID id, String nom, ZoneId fuseau, boolean estOuvert) {

    public SiteTraiteurVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(fuseau, "fuseau");
    }
}
