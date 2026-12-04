package ca.vinaitsolution.vinafoodservice.tarification.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Liste de prix d'un fournisseur chargée depuis un fichier CSV, entrée en vigueur à une date (EF-09). */
public record ChargerListePrixCommande(LocataireId locataire, Saisie saisie, Acteur auteur) {

    /** Fournisseur, date d'entrée en vigueur et contenu du fichier, tels que reçus. */
    public record Saisie(Optional<UUID> fournisseurId, Optional<LocalDate> enVigueurLe, byte[] contenu) {
    }
}
