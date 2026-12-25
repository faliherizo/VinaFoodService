package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Produit livré à la place de l'article : description, prix par unité de commande s'il diffère, acceptation par le chef ; et, pour une
 * autre denrée choisie chez le fournisseur (VF-91), sa denrée et son article (ensemble ; la description devient alors facultative).
 */
public record SubstitutionReceptionDemande(String description, BigDecimal prix, Boolean estAcceptee, UUID denreeId, UUID articleId) {
}
