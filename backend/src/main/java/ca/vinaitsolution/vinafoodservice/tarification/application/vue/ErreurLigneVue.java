package ca.vinaitsolution.vinafoodservice.tarification.application.vue;

import java.util.Optional;

/** Erreur d'une ligne : colonne en cause (absente : la ligne entière) et code. */
public record ErreurLigneVue(Optional<String> colonne, String code) {
}
