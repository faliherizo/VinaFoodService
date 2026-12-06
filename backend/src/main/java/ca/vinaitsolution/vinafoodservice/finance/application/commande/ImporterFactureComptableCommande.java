package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import java.util.Objects;
import java.util.UUID;

/**
 * Facture reçue du système comptable (VF-27, I8) : fournisseur (code comptable traduit) et la saisie qu'elle donne, soumise aux mêmes
 * contrôles qu'une facture saisie à l'écran.
 */
public record ImporterFactureComptableCommande(UUID fournisseur, SaisirFactureCommande saisie) {

    public ImporterFactureComptableCommande {
        Objects.requireNonNull(fournisseur, "fournisseur");
        Objects.requireNonNull(saisie, "saisie");
    }
}
