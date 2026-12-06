package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.util.UUID;

/** Règle enregistrée : son identifiant ({@code valeur}, objet consigné au journal de configuration) et sa nouvelle version. */
public record RegleEnregistreeVue(UUID valeur, long version) {
}
