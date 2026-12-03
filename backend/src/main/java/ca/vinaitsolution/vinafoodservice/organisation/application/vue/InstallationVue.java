package ca.vinaitsolution.vinafoodservice.organisation.application.vue;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Installation telle que listée et publiée ; « active » est évaluée au jour demandé. */
public record InstallationVue(UUID id, String code, String nom, LocalDate activeDu, Optional<LocalDate> activeAu,
                              boolean estActive, Optional<UUID> typeId) {
}
