package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PertesValorisees;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Pertes en vigueur d'un objet (mets ou denrée) à un site et à un repas facultatif pendant une période (VF-24). */
public record PerteObjetVue(UUID siteId, Optional<UUID> typeRepasId, UUID objetId, String nom, PertesValorisees pertes) {

    public PerteObjetVue {
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(typeRepasId, "typeRepasId");
        Objects.requireNonNull(objetId, "objetId");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(pertes, "pertes");
    }
}
