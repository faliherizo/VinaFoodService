package ca.vinaitsolution.vinafoodservice.menu.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Nouveau cycle de menus d'un site, tel que reçu ; le gestionnaire valide tout ensemble. */
public record CreerCycleCommande(LocataireId locataire, Optional<UUID> siteId, String nom, Periode periode) {

    /** Durée en jours et premier jour. */
    public record Periode(Integer dureeJours, Optional<LocalDate> debut) {
    }
}
