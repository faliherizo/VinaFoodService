package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ParametresRegle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Severite;

import java.util.Objects;
import java.util.UUID;

/** Règle de composition du tenant : stratégie, paramètres, sévérité, activation et version (ADR 0040). */
public record RegleVue(UUID id, String strategie, ParametresRegle parametres, Severite severite, boolean estActive, long version) {

    public RegleVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(strategie, "strategie");
        Objects.requireNonNull(parametres, "parametres");
        Objects.requireNonNull(severite, "severite");
    }
}
