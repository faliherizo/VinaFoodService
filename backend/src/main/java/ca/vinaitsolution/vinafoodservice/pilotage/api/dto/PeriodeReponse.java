package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.time.LocalDate;

/** Période, bornes incluses. */
public record PeriodeReponse(LocalDate debut, LocalDate fin) {
}
