package ca.vinaitsolution.vinafoodservice.tarification.infrastructure.persistance.enregistrement;

import java.math.BigDecimal;
import java.util.UUID;

/** Prix en vigueur d'un article, projeté par la requête (aucune entité chargée). */
public record PrixEnVigueurEnregistrement(UUID articleId, BigDecimal montant) {
}
