package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Avis de livraison comparé à sa commande (EF-41) : livraison prévue, conformité et écarts expliqués ligne par ligne
 * ({@code CONFORME}, {@code QUANTITE}, {@code MANQUANT}, {@code SUBSTITUTION}, {@code NON_COMMANDE}), servant au pré-remplissage de la
 * réception.
 */
public record AvisLivraisonDetailReponse(AvisLivraisonReponse avis, LocalDate livraisonPrevue, boolean conforme,
                                         List<EcartAvisLivraisonReponse> ecarts) {

    /** Écart d'une ligne : type, ligne commandée, ligne annoncée et différence annoncée moins commandée (unités de commande). */
    public record EcartAvisLivraisonReponse(String type, LigneCommandeeAvisReponse commandee, LigneAnnonceeAvisReponse annoncee,
                                            BigDecimal difference) {
    }

    /** Ligne de la commande : code produit, denrée, format et quantité commandée. */
    public record LigneCommandeeAvisReponse(String codeProduit, String denree, String format, BigDecimal quantite) {
    }

    /** Ligne de l'avis : code produit, quantité annoncée, lot et date de péremption annoncés ({@code null} : non annoncés). */
    public record LigneAnnonceeAvisReponse(String codeProduit, BigDecimal quantite, String lot, LocalDate peremption) {
    }
}
