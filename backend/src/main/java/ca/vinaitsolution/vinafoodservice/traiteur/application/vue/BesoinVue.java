package ca.vinaitsolution.vinafoodservice.traiteur.application.vue;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;

/** Besoin exprimé par le résident, tel qu'enregistré. */
public record BesoinVue(UUID typeTraiteurId, LocalDate date, LocalTime heure, int personnes, String lieu, Optional<String> restrictions,
                        Optional<String> remarques) {
}
