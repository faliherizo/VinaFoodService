package ca.vinaitsolution.vinafoodservice.configuration.application.vue;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Champ saisi (MT-06 b, règle 1) : chaque élément contrôlé par champ à la création ou à la rédaction. */
public record SaisieChampVue(Optional<String> code, Map<String, String> libelles, Optional<String> type, boolean estObligatoire,
                             Optional<Integer> longueurMaximale, Optional<BigDecimal> minimum, Optional<BigDecimal> maximum,
                             Optional<UUID> catalogue) {

    public SaisieChampVue {
        libelles = Map.copyOf(libelles);
    }
}
