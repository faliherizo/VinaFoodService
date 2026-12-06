package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.util.UUID;

/** Filtres de la liste des réceptions : site, fournisseur ; page et taille. */
public record ReceptionsDemande(UUID siteId, UUID fournisseurId, Integer page, Integer taille) {
}
