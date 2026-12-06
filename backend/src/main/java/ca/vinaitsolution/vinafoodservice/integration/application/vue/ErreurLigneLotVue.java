package ca.vinaitsolution.vinafoodservice.integration.application.vue;

import java.util.Optional;

/** Erreur d'une ligne du rapport : colonne fautive (nom fr-CA ; absente pour la ligne entière) et code stable. */
public record ErreurLigneLotVue(Optional<String> colonne, String code) {
}
