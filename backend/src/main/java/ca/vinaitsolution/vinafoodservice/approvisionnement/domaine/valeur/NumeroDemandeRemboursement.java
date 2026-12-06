package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.util.Objects;

/**
 * Numéro d'une demande de remboursement : celui de la commande, préfixé de « R » (« C-2026-0142 » → « R-2026-0142 ») ; une commande a
 * au plus une réception, donc au plus une demande.
 */
public record NumeroDemandeRemboursement(String valeur) {

    public NumeroDemandeRemboursement {
        Objects.requireNonNull(valeur, "valeur");
        if (!valeur.matches("R-\\d{4}-\\d{4,6}")) {
            throw new IllegalArgumentException("Numéro de demande de remboursement mal formé");
        }
    }

    public static NumeroDemandeRemboursement de(NumeroCommandeFournisseur commande) {
        return new NumeroDemandeRemboursement("R" + commande.valeur().substring(1));
    }
}
