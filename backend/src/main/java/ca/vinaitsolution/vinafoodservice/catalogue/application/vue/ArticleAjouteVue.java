package ca.vinaitsolution.vinafoodservice.catalogue.application.vue;

import java.util.UUID;

/** Article ajouté : son identifiant et la nouvelle version de la denrée. */
public record ArticleAjouteVue(UUID id, long version) {
}
