package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Congélation (EF-44) : un surplus ({@code surplusId}, quantité en portions) ou une denrée ({@code denreeId}, lot facultatif, quantité
 * et unité) ; jour de congélation (aujourd'hui sans valeur), durée de conservation, lieu et précision de l'emplacement.
 */
public record CongelationDemande(UUID surplusId, UUID denreeId, UUID lotId, BigDecimal quantite, UUID uniteId, LocalDate congeleLe,
                                 UUID dureeId, UUID lieuId, String precision) {
}
