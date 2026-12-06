package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Besoins d'un site sur une période (EF-36) : stratégie de prévision et désignation, répartition des présences entre les choix,
 * tenue de l'inventaire, besoins par denrée (unité principale) et lacunes qui rendent le calcul partiel, chacune nommée (ADR 0104).
 */
public record BesoinsReponse(LocalDate du, LocalDate au, String strategiePrevision, boolean estPrevisionDesignee, String repartition,
                             boolean estStockTenu, List<BesoinReponse> besoins, LacunesReponse lacunes) {

    public BesoinsReponse {
        besoins = List.copyOf(besoins);
    }
}
