package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;

/** Produit livré à la place de l'article : description, prix par unité de commande s'il diffère, acceptation par le chef. */
public record SubstitutionReceptionDemande(String description, BigDecimal prix, Boolean estAcceptee) {
}
