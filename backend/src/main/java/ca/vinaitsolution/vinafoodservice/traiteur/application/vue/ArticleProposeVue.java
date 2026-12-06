package ca.vinaitsolution.vinafoodservice.traiteur.application.vue;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

/** Article de la proposition retenue : nature ({@code METS}, {@code DENREE}), objet, nom retenu, quantité, unité d'une denrée. */
public record ArticleProposeVue(String nature, UUID objetId, String nom, BigDecimal quantite, Optional<UUID> uniteId) {
}
