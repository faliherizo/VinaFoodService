package ca.vinaitsolution.vinafoodservice.traiteur.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Dépôt d'une demande de traiteur par un résident, pour un site (EF-57). */
public record DeposerDemandeCommande(LocataireId locataire, Acteur demandeur, Optional<UUID> siteId, BesoinSaisiCommande besoin) {

    public DeposerDemandeCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(demandeur, "demandeur");
        Objects.requireNonNull(siteId, "siteId");
        Objects.requireNonNull(besoin, "besoin");
    }
}
