package ca.vinaitsolution.vinafoodservice.tarification.application.vue;

import java.util.UUID;

/** Article reconnu d'une ligne : article, denrée, désignation et format au moment du chargement. */
public record ArticleLigneVue(UUID articleId, UUID denreeId, String designation, String format) {
}
