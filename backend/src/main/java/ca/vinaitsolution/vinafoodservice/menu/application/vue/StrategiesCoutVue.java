package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.List;
import java.util.Objects;

/**
 * Stratégie du coût par convive retenue par le tenant (et sa version), celle qui s'applique (les parts égales si le logiciel n'offre
 * plus la retenue) et les stratégies offertes par le logiciel, dans l'ordre (VF-89, ADR 0204).
 */
public record StrategiesCoutVue(ParametresCoutVue retenue, String appliquee, List<String> offertes) {

    public StrategiesCoutVue {
        Objects.requireNonNull(retenue, "retenue");
        Objects.requireNonNull(appliquee, "appliquee");
        offertes = List.copyOf(offertes);
    }
}
