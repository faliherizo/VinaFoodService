package ca.vinaitsolution.vinafoodservice.configuration.application.vue;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Formulaire saisi : code, libellés par langue (français requis), champs. */
public record SaisieFormulaireVue(Optional<String> code, Map<String, String> libelles, List<SaisieChampVue> champs) {

    public SaisieFormulaireVue {
        libelles = Map.copyOf(libelles);
        champs = List.copyOf(champs);
    }
}
