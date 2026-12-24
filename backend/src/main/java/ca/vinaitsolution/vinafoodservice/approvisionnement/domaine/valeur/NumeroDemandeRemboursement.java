package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;

/**
 * Numéro d'une demande de remboursement : celui de la commande, préfixé de « R » (« C-2026-0142 » → « R-2026-0142 ») ; une réception
 * a au plus une demande, et une réception suivante (VF-91) y ajoute son rang (« R-2026-0142-2 »).
 */
public record NumeroDemandeRemboursement(String valeur) {

    public NumeroDemandeRemboursement {
        Objects.requireNonNull(valeur, "valeur");
        if (!valeur.matches("R-\\d{4}-\\d{4,6}(-\\d{1,3})?")) {
            throw new IllegalArgumentException("Numéro de demande de remboursement mal formé");
        }
    }

    public static NumeroDemandeRemboursement de(NumeroCommandeFournisseur commande) {
        return de(commande, 1);
    }

    /** Numéro de la demande de la réception de ce rang : sans suffixe pour la première. */
    public static NumeroDemandeRemboursement de(NumeroCommandeFournisseur commande, int rang) {
        return new NumeroDemandeRemboursement("R" + commande.valeur().substring(1) + (rang == 1 ? "" : "-" + rang));
    }
}
