package ca.vinaitsolution.vinafoodservice.configuration.application.vue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Version publiée d'un formulaire, publiée aux autres modules (saisie d'un événement, MT-06 b). */
public record FormulairePublieVue(UUID id, String code, Map<String, String> libelles, int version, List<ChampVue> champs) {

    public FormulairePublieVue {
        libelles = Map.copyOf(libelles);
        champs = List.copyOf(champs);
    }
}
