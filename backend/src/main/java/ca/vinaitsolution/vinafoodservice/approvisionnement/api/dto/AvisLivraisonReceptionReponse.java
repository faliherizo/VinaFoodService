package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Avis de livraison le plus récent du fournisseur, proposé à la saisie de la réception (VF-53, EF-41) : numéro, réception, livraison
 * prévue, conformité et constats expliqués ({@code CONFORME}, {@code QUANTITE}, {@code MANQUANT}, {@code SUBSTITUTION},
 * {@code NON_COMMANDE}) avec la ligne commandée et la ligne annoncée (lot et péremption compris) qui fondent chacun.
 */
public record AvisLivraisonReceptionReponse(UUID id, String numero, Instant recuLe, LocalDate livraisonPrevue, boolean conforme,
                                            List<EcartAvisReponse> ecarts) {

    public AvisLivraisonReceptionReponse {
        ecarts = List.copyOf(ecarts);
    }

    /** Constat d'une ligne : type, ligne commandée, ligne annoncée ({@code null} selon le type), annoncé moins commandé. */
    public record EcartAvisReponse(String type, LigneCommandeeReponse commandee, LigneAnnonceeReponse annoncee, BigDecimal difference) {
    }

    /** Ligne de la commande : code produit, denrée, format et quantité commandée (unités de commande). */
    public record LigneCommandeeReponse(String codeProduit, String denree, String format, BigDecimal quantite) {
    }

    /** Ligne de l'avis : code produit, quantité, lot et date de péremption annoncés ({@code null} : non annoncés). */
    public record LigneAnnonceeReponse(String codeProduit, BigDecimal quantite, String lot, LocalDate peremption) {
    }
}
