package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.List;

/** Scénarios enregistrés comparés côte à côte, recalculés au même instant sur la même période (VF-20). */
public record ComparaisonVue(List<SimulationVue> simulations) {

    public ComparaisonVue {
        simulations = List.copyOf(simulations);
    }
}
