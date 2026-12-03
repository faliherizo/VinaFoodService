package ca.vinaitsolution.vinafoodservice.notification.application.vue;

import java.util.List;
import java.util.Map;

/** Destinataires par type (adresses triées) et types proposés par la plateforme. */
public record DestinatairesVue(Map<String, List<String>> parType, List<String> types) {

    public DestinatairesVue {
        parType = Map.copyOf(parType);
        types = List.copyOf(types);
    }
}
