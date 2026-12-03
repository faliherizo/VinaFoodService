package ca.vinaitsolution.vinafoodservice.referentiel.application.vue;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Type d'identifiant tel qu'affiché et publié aux autres modules (lecture seule). */
public record TypeIdentifiantVue(UUID id, String code, Map<String, String> libelles, String portee,
                                 String algorithmeValidation, Optional<String> parametreValidation, String sensibilite,
                                 int caracteresVisibles, boolean estUnique, boolean exigeMotifDemasquage,
                                 boolean estActif, Optional<String> justificationActivation) {

    public TypeIdentifiantVue {
        libelles = Map.copyOf(libelles);
    }
}
