package ca.vinaitsolution.vinafoodservice.configuration.application.vue;

import java.util.List;
import java.util.Map;

/** Complément d'aide d'un écran (MT-11) : clé de l'écran et blocs par langue (fr-CA toujours présent). */
public record ComplementAideVue(String cle, Map<String, List<BlocAideVue>> blocs) {

    public ComplementAideVue {
        blocs = Map.copyOf(blocs);
    }
}
