package ca.vinaitsolution.vinafoodservice.production.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Inscription d'un surplus au registre (EF-45) ; les champs absents sont rapportés par le gestionnaire. */
public record EnregistrerSurplusCommande(LocataireId locataire, Mets mets, Conservation conservation, Acteur auteur) {

    /** Site, jour, type de repas, mets et portions saisis. */
    public record Mets(Optional<UUID> siteId, Optional<LocalDate> jour, Optional<UUID> typeRepasId, Optional<UUID> recetteId,
                       BigDecimal portions) {

        public Mets {
            Objects.requireNonNull(siteId, "siteId");
            Objects.requireNonNull(jour, "jour");
            Objects.requireNonNull(typeRepasId, "typeRepasId");
            Objects.requireNonNull(recetteId, "recetteId");
        }
    }

    /** Lieu de rangement et date limite ; sans date, le jour du repas plus la durée de conservation du tenant. */
    public record Conservation(Optional<UUID> lieuId, Optional<LocalDate> utiliserAuPlusTard) {

        public Conservation {
            Objects.requireNonNull(lieuId, "lieuId");
            Objects.requireNonNull(utiliserAuPlusTard, "utiliserAuPlusTard");
        }
    }

    public EnregistrerSurplusCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(mets, "mets");
        Objects.requireNonNull(conservation, "conservation");
        Objects.requireNonNull(auteur, "auteur");
    }
}
