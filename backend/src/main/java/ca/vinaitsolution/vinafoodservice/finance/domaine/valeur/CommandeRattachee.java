package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Commande fournisseur que la facture règle (référence logique vers le module approvisionnement) et son numéro lisible. */
public record CommandeRattachee(UUID id, String numero) {

    public CommandeRattachee {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(numero, "numero");
    }
}
