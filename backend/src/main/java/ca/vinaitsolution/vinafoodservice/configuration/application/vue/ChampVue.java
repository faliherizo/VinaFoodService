package ca.vinaitsolution.vinafoodservice.configuration.application.vue;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Champ d'une version de formulaire, tel que publié aux autres modules. */
public record ChampVue(String code, Map<String, String> libelles, String type, boolean estObligatoire, Optional<Integer> longueurMaximale,
                       Optional<BigDecimal> minimum, Optional<BigDecimal> maximum, Optional<UUID> catalogue) {

    public ChampVue {
        libelles = Map.copyOf(libelles);
    }
}
