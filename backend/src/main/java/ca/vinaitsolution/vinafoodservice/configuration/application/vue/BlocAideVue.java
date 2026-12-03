package ca.vinaitsolution.vinafoodservice.configuration.application.vue;

import java.util.Optional;

/** Bloc d'un complément d'aide : {@code PARAGRAPHE} (texte) ou {@code LIEN} (libellé, adresse). */
public record BlocAideVue(String type, Optional<String> texte, Optional<String> libelle, Optional<String> adresse) {
}
