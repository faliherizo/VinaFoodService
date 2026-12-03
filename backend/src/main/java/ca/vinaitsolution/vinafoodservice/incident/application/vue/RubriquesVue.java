package ca.vinaitsolution.vinafoodservice.incident.application.vue;

import java.time.Instant;

/** Les six rubriques saisies ou lues (CT-10.15.04 b). */
public record RubriquesVue(String renseignementsVises, String circonstances, Instant periodeDebut, Instant periodeFin, Instant priseConnaissance,
                           long personnesConcernees, long personnesAuQuebec, String mesures) {
}
