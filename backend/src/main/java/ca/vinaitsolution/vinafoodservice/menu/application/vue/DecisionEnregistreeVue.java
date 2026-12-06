package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.UUID;

/** Décision enregistrée et version du cycle qui en résulte (inchangée pour un refus ou un réemploi daté). */
public record DecisionEnregistreeVue(UUID id, long version) {
}
