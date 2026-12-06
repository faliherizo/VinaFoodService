package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Commande d'achat envoyée à un fournisseur (référence logique vers le module approvisionnement). */
public record CommandeId(UUID valeur) {

    public CommandeId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
