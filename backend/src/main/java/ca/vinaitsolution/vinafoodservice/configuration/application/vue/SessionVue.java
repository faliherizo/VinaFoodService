package ca.vinaitsolution.vinafoodservice.configuration.application.vue;

import java.util.List;

/** Session de l'utilisateur (MT-06 a, règle 1) : sujet, permissions effectives triées, indicateurs visibles dans l'ordre. */
public record SessionVue(String sujet, List<String> permissions, List<String> indicateurs) {

    public SessionVue {
        permissions = List.copyOf(permissions);
        indicateurs = List.copyOf(indicateurs);
    }
}
