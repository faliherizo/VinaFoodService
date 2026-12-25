package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PertesValorisees;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Pertes en vigueur d'un objet (mets ou denrée) à un site et à un repas facultatif pendant une période (VF-24), pour une catégorie et
 * une cause du tenant (VF-98).
 */
public record PerteObjetVue(UUID siteId, Optional<UUID> typeRepasId, UUID objetId, String nom, PertesValorisees pertes,
                            Classement classement) {

    /** Catégorie et cause des pertes en vigueur (celles de la correction, pour une perte corrigée). */
    public record Classement(UUID categorieId, UUID causeId) {

        public Classement {
            Objects.requireNonNull(categorieId, "categorieId");
            Objects.requireNonNull(causeId, "causeId");
        }
    }

    public PerteObjetVue {
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(typeRepasId, "typeRepasId");
        Objects.requireNonNull(objetId, "objetId");
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(pertes, "pertes");
        Objects.requireNonNull(classement, "classement");
    }
}
