package ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue;

import java.util.Objects;
import java.util.Optional;

/** Canal d'envoi d'un fournisseur : adresse de l'avis (facultative ; le portail vaut toujours) et version (0 : jamais réglé). */
public record CanalVue(Optional<String> courriel, long version) {

    public static final CanalVue JAMAIS_REGLE = new CanalVue(Optional.empty(), 0);

    public CanalVue {
        Objects.requireNonNull(courriel, "courriel");
    }
}
