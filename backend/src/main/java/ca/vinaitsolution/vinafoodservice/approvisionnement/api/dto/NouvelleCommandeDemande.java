package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.time.LocalDate;
import java.util.UUID;

/** Préparation d'une commande : site, fournisseur, jours de menus couverts (1 à 31) et livraison prévue. */
public record NouvelleCommandeDemande(UUID siteId, UUID fournisseurId, LocalDate du, LocalDate au, LocalDate livraisonLe) {
}
