package ca.vinaitsolution.vinafoodservice.prevision.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/** Nouvelle cédule d'un contingent sur un site, telle que reçue. */
public record DefinirCeduleCommande(LocataireId locataire, ContingentId contingent, Horaire horaire) {

    /** Site, rotation et première arrivée ; chaque élément peut manquer, le gestionnaire les valide ensemble. */
    public record Horaire(Optional<UUID> siteId, Integer joursPresents, Integer joursAbsents, Optional<LocalDate> premiereArrivee) {
    }
}
