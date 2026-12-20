package ca.vinaitsolution.vinafoodservice.integration.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.AvisLivraison;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.AvisLivraisonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CommandeRattachee;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NumeroAvis;

import java.util.Optional;

/** Avis de livraison reçus (EF-41, ADR 0158), en ajout seul. */
public interface AvisLivraisonRepository {

    /** Ajoute l'avis ; faux, sans rien écrire, si ce fournisseur a déjà envoyé un avis de ce numéro (idempotence). */
    boolean ajouter(AvisLivraison avis);

    Optional<AvisLivraison> charger(LocataireId locataire, AvisLivraisonId avis);

    Optional<AvisLivraison> parNumero(LocataireId locataire, FournisseurId fournisseur, NumeroAvis numero);

    /** L'avis reçu le plus récemment pour cette commande (à réception égale, le plus grand identifiant) ; vide s'il n'y en a aucun. */
    Optional<AvisLivraison> dernierPourCommande(LocataireId locataire, CommandeRattachee commande);
}
