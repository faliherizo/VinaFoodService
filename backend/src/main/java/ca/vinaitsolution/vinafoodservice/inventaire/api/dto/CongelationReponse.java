package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Inscription du registre de congélation (EF-44) : produit, quantité congelée et restante ({@code uniteId} absente : portions), jour
 * de congélation, durée, emplacement, date limite calculée et son échéance, auteur (nom affiché) et instant.
 */
public record CongelationReponse(UUID id, ProduitCongeleReponse produit, BigDecimal quantite, BigDecimal restante, UUID uniteId,
                                 LocalDate congeleLe, DureeCongelationReponse duree, EmplacementCongelationReponse emplacement,
                                 LocalDate utiliserAuPlusTard, String echeance, String auteur, Instant enregistreLe) {
}
