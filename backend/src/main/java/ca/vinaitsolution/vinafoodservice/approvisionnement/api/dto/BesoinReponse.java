package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Besoin d'une denrée : quantités des menus, stock, en attente et net, recettes qui y contribuent ; partiel si un ingrédient manque. */
public record BesoinReponse(UUID denreeId, String denree, UUID uniteId, BigDecimal menus, BigDecimal stock, BigDecimal enAttente,
                            BigDecimal net, boolean estPartiel, List<ContributionReponse> contributions) {

    public BesoinReponse {
        contributions = List.copyOf(contributions);
    }
}
