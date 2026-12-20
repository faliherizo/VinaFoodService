package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Site lisible et types d'alerte dont l'utilisateur y lit la source (VF-50), dans l'ordre du catalogue des types. */
public record SiteAbonnableVue(UUID id, String nom, List<TypeAlerte> types) {

    public SiteAbonnableVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(nom, "nom");
        types = List.copyOf(types);
    }
}
