package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Décompte publié des commandes d'un site (VF-25) : à valider, et envoyées encore attendues. */
public record CommandesSitePublieesVue(UUID siteId, long aValider, long envoyees) {

    public CommandesSitePublieesVue {
        Objects.requireNonNull(siteId, "siteId");
    }
}
