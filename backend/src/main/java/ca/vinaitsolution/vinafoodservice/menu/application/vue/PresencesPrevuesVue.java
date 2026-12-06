package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PresencesPrevues;

import java.util.Map;
import java.util.Objects;

/** Présences prévues d'une période, vues du menu : code de la stratégie du tenant et présences de chaque repas daté. */
public record PresencesPrevuesVue(String strategie, Map<PresencesPrevues.RepasPrevu, Integer> repas) {

    public PresencesPrevuesVue {
        Objects.requireNonNull(strategie, "strategie");
        repas = Map.copyOf(repas);
    }
}
