package ca.vinaitsolution.vinafoodservice.tarification.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Nouveau contrat d'approvisionnement (EF-43). */
public record CreerContratCommande(LocataireId locataire, Saisie saisie, Acteur auteur) {

    /** Fournisseur, numéro, début, fin et sites desservis, tels que saisis. */
    public record Saisie(Optional<UUID> fournisseurId, String numero, Optional<LocalDate> debut, Optional<LocalDate> fin,
                         List<UUID> siteIds) {

        public Saisie {
            siteIds = List.copyOf(siteIds);
        }
    }
}
