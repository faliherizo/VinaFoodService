package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.util.UUID;

/** Produit congelé : {@code DENREE} (denrée, lot congelé, numéro) ou {@code SURPLUS} (surplus d'origine), et son nom. */
public record ProduitCongeleReponse(String type, String nom, UUID denreeId, UUID lotId, String numeroLot, UUID surplusId) {
}
