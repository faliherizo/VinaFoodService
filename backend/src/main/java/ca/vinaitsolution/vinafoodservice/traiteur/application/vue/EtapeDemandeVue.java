package ca.vinaitsolution.vinafoodservice.traiteur.application.vue;

import java.time.Instant;
import java.util.Optional;

/** Étape du journal d'une demande : état atteint, instant et message du chef ; sans le nom de la personne. */
public record EtapeDemandeVue(String etat, Instant le, Optional<String> message) {
}
