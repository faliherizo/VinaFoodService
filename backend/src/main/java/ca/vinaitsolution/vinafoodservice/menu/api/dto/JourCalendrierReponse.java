package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Une date du calendrier ; {@code jourCycle} nul avant le premier jour, {@code journeeThematiqueId} nul sans exception. */
public record JourCalendrierReponse(LocalDate date, Integer jourCycle, UUID journeeThematiqueId,
                                    List<ContingentPresentReponse> contingents, int effectifPrevu) {
}
