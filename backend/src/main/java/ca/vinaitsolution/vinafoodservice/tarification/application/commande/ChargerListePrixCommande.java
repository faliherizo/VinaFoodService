package ca.vinaitsolution.vinafoodservice.tarification.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SourcePrix;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Liste de prix d'un fournisseur chargée depuis un fichier CSV, entrée en vigueur à une date (EF-09) ; sa provenance : un fichier
 * déposé (VF-03) ou l'API du fournisseur (VF-28), soumis au même contrôle.
 */
public record ChargerListePrixCommande(LocataireId locataire, Saisie saisie, Acteur auteur, SourcePrix source) {

    public ChargerListePrixCommande {
        Objects.requireNonNull(source, "source");
    }

    /** Liste déposée en fichier (VF-03). */
    public ChargerListePrixCommande(LocataireId locataire, Saisie saisie, Acteur auteur) {
        this(locataire, saisie, auteur, SourcePrix.FICHIER);
    }

    /** Fournisseur, date d'entrée en vigueur et contenu du fichier, tels que reçus. */
    public record Saisie(Optional<UUID> fournisseurId, Optional<LocalDate> enVigueurLe, byte[] contenu) {
    }
}
