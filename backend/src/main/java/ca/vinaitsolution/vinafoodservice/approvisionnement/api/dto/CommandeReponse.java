package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Commande listée : numéro, site, fournisseur (noms vides si l'organisation ne les connaît plus), livraison, état, montant, lignes. */
public record CommandeReponse(UUID id, String numero, UUID siteId, String site, UUID fournisseurId, String fournisseur, LocalDate livraisonLe,
                              String etat, BigDecimal montant, int lignes) {
}
