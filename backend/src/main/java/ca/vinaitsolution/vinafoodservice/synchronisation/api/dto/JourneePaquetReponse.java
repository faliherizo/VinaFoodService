package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.time.LocalDate;
import java.util.List;

/** Journée de production du site : jour, types de repas en vigueur, productions du jour, seuil d'écart du tenant (%). */
public record JourneePaquetReponse(LocalDate jour, List<TypeRepasPaquetReponse> typesRepas, List<ProductionPaquetReponse> productions,
                                   int seuilEcartPourcentage) {
}
