package ca.vinaitsolution.vinafoodservice.traiteur.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Article proposé par le chef : {@code METS} (portions) ou {@code DENREE} (unité principale), objet et quantité (> 0, ≤ 100 000). */
public record ArticleTraiteurDemande(String nature, UUID objetId, BigDecimal quantite) {
}
