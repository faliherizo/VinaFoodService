package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Demande de crédit ou de charge : numéro, nature, état, destinataire, facture, montant et devise, préparation, version. */
public record DemandeAjustementReponse(UUID id, String numero, String nature, String etat, UUID fournisseurId, String fournisseurNom,
                                       UUID siteId, UUID factureId, String factureNumero, BigDecimal montant, String devise,
                                       ActeAjustementReponse preparee, long version) {

    /** Acte : sujet de l'auteur et instant. */
    public record ActeAjustementReponse(String par, Instant le) {
    }
}
