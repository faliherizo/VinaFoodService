package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Article attendu : denrée, format, quantité commandée, quantité livrée au dernier constat (absente sans constat) et ce que l'avis de
 * livraison du fournisseur en annonce (absent sans avis, VF-55).
 */
public record ArticlePaquetReponse(UUID denreeId, String denreeNom, String format, BigDecimal commandee, BigDecimal livree,
                                   AnnonceAvisPaquetReponse annonce) {
}
