package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.util.Objects;
import java.util.UUID;

/** Nombre compté à un site (cycles en validation, présences prévues). */
public record DecompteSitePilotageVue(UUID siteId, long nombre) {

    public DecompteSitePilotageVue {
        Objects.requireNonNull(siteId, "siteId");
    }
}
