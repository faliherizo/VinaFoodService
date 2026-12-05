package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/** Ingrédient prévu d'une version : son rang (à partir de 1), sa denrée, sa quantité pour les portions de base et son unité. */
public record LigneCompositionVue(int rang, UUID denreeId, BigDecimal quantite, UUID uniteId) {
}
