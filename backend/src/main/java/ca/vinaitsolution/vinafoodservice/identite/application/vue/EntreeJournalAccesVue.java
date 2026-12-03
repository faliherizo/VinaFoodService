package ca.vinaitsolution.vinafoodservice.identite.application.vue;

import java.time.Instant;

/** Entrée du journal des accès ; sujet, méthode et origine vides s'ils sont inconnus. */
public record EntreeJournalAccesVue(Instant horodatage, String nature, String sujet, String methode, String origine, String detail) {
}
