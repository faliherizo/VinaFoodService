package ca.vinaitsolution.vinafoodservice.prevision.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Saisie de la présence réelle d'un repas (VF-16, CA-1) ; les champs absents sont rapportés par le gestionnaire. */
public record EnregistrerPresenceReelleCommande(LocataireId locataire, Saisie saisie, Acteur auteur) {

    /** Site, jour, type de repas et nombre saisis. */
    public record Saisie(Optional<UUID> siteId, Optional<LocalDate> jour, Optional<UUID> typeRepasId, Integer nombre) {

        public Saisie {
            Objects.requireNonNull(siteId, "siteId");
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(typeRepasId, "typeRepasId");
        }
    }

    public EnregistrerPresenceReelleCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(saisie, "saisie");
        Objects.requireNonNull(auteur, "auteur");
    }
}
