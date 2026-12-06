package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.port.DenreesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SitesPilotage;

import java.util.Objects;

/** Références des paramètres des alertes : denrées du catalogue et sites du tenant. */
public record ReferencesAlertes(DenreesPilotage denrees, SitesPilotage sites) {

    public ReferencesAlertes {
        Objects.requireNonNull(denrees, "denrees");
        Objects.requireNonNull(sites, "sites");
    }
}
