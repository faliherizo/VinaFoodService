package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.util.UUID;

/** Emplacement d'un produit congelé : lieu de stockage, son nom à l'inscription, précision. */
public record EmplacementCongelationReponse(UUID lieuId, String nomLieu, String precision) {
}
