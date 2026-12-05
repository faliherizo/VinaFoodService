package ca.vinaitsolution.vinafoodservice.cout.application.vue;

import java.util.Optional;
import java.util.UUID;

/** Fournisseur d'un contrat qui dessert le site à la date (EF-10) et son nom ; vide si l'organisation ne le connaît plus. */
public record FournisseurSiteVue(UUID id, Optional<String> nom) {
}
