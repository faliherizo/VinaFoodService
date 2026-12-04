package ca.vinaitsolution.vinafoodservice.catalogue.api.dto;

import java.util.UUID;

/** Nouvelle denrée : code, nom, catégorie et unité principale. */
public record NouvelleDenreeDemande(String code, String nom, UUID categorieId, UUID unitePrincipaleId) {
}
