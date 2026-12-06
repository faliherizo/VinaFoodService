package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Optional;

/** Commence la réception d'une commande envoyée avec le bon de livraison remis (EF-39, EF-41). */
public record CommencerReceptionCommande(LocataireId locataire, CommandeId commande, Bon bon, Acteur auteur) {

    /** Numéro du bon de livraison et jour de la livraison, tels que saisis. */
    public record Bon(Optional<String> numero, Optional<LocalDate> livreLe) {
    }
}
