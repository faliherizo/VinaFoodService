package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Optional;

/** Préparer la commande d'un site à un fournisseur, pour les menus d'une période, livrée un jour donné (EF-36). */
public record PreparerCommandeCommande(LocataireId locataire, SiteId site, Demande demande, Acteur auteur) {

    /** Fournisseur, jours de menus couverts et jour de livraison, tels que saisis (absents : refus par champ). */
    public record Demande(Optional<FournisseurId> fournisseur, LocalDate du, LocalDate au, Optional<LocalDate> livraisonLe) {
    }
}
