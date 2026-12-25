package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.List;

/**
 * Types de repas, familles d'aliments, types de plat et types de site (portée d'une règle, VF-90) du tenant, tels que le menu les
 * propose (ADR 0005).
 */
public record ReferencesMenuVue(List<ReferenceMenuVue> typesRepas, List<ReferenceMenuVue> familles, List<ReferenceMenuVue> typesPlat,
                                List<ReferenceMenuVue> typesSite) {

    public ReferencesMenuVue {
        typesRepas = List.copyOf(typesRepas);
        familles = List.copyOf(familles);
        typesPlat = List.copyOf(typesPlat);
        typesSite = List.copyOf(typesSite);
    }
}
