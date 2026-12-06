package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Paiement reçu du système comptable (VF-27, I8), inscrit en débours : fait stable (gage d'idempotence), fournisseur et numéro de la
 * facture réglée, date, montant et référence du paiement.
 */
public record ImporterPaiementComptableCommande(LocataireId locataire, Reglement reglement, SaisirDeboursCommande.Saisie saisie,
                                                Acteur auteur) {

    /** Fait d'origine, fournisseur et numéro de la facture réglée. */
    public record Reglement(UUID fait, UUID fournisseur, Optional<String> numeroFacture) {

        public Reglement {
            Objects.requireNonNull(fait, "fait");
            Objects.requireNonNull(fournisseur, "fournisseur");
            Objects.requireNonNull(numeroFacture, "numeroFacture");
        }
    }

    public ImporterPaiementComptableCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(reglement, "reglement");
        Objects.requireNonNull(saisie, "saisie");
        Objects.requireNonNull(auteur, "auteur");
    }
}
