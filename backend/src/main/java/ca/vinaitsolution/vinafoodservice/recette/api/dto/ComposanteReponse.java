package ca.vinaitsolution.vinafoodservice.recette.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Choix possible d'une composante substituable (EF-02) : denrée prévue ou substitut, sa quantité pour les portions de base, ses
 * allergènes déclarés au catalogue, s'il est la denrée prévue et s'il est le choix retenu par la lecture.
 */
public record ComposanteReponse(UUID denreeId, String code, String nom, BigDecimal quantite, UUID uniteId,
                                List<AllergenePresenceReponse> allergenes, boolean estPrevue, boolean estRetenue) {
}
