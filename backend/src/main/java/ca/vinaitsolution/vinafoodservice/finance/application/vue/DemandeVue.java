package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Demande telle que listée : numéro, nature, état, fournisseur, site, facture d'origine, montant, préparation et version. */
public record DemandeVue(UUID id, String numero, NatureAjustement nature, EtatAjustement etat, Destinataire destinataire, Facture facture,
                         Montant montant, Preparation preparation, long version) {

    /** Fournisseur (et son nom retenu sur la facture) et site livré. */
    public record Destinataire(UUID fournisseurId, String fournisseurNom, UUID siteId) {
    }

    /** Facture d'origine et son numéro. */
    public record Facture(UUID id, String numero) {
    }

    /** Montant demandé et sa devise. */
    public record Montant(BigDecimal valeur, String devise) {
    }

    /** Qui a préparé la demande, et quand. */
    public record Preparation(String par, Instant le) {
    }
}
