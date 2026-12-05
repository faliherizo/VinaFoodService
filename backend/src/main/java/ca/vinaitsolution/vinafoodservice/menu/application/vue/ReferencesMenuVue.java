package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.List;

/** Types de repas, familles d'aliments et types de plat du tenant, tels que le menu les propose (ADR 0005). */
public record ReferencesMenuVue(List<ReferenceMenuVue> typesRepas, List<ReferenceMenuVue> familles, List<ReferenceMenuVue> typesPlat) {

    public ReferencesMenuVue {
        typesRepas = List.copyOf(typesRepas);
        familles = List.copyOf(familles);
        typesPlat = List.copyOf(typesPlat);
    }
}
