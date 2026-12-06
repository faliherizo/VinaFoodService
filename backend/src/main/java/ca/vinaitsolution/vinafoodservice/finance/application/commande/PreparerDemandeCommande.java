package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Préparation d'une demande de crédit ou de charge à partir de lignes en écart d'une facture, avec son motif. */
public record PreparerDemandeCommande(LocataireId locataire, Optional<UUID> facture, List<UUID> denrees, Optional<String> motif,
                                      Acteur auteur) {

    public PreparerDemandeCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(facture, "facture");
        denrees = List.copyOf(denrees);
        Objects.requireNonNull(motif, "motif");
        Objects.requireNonNull(auteur, "auteur");
    }
}
