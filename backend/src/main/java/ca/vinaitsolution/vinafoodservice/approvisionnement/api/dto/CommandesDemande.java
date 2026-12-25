package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.StatutCommandeFournisseur;

import java.util.UUID;

/** Filtres de la liste des commandes : site, fournisseur, état, statut affiché (VF-92) ; page et taille. */
public record CommandesDemande(UUID siteId, UUID fournisseurId, EtatCommandeFournisseur etat, StatutCommandeFournisseur statut, Integer page,
                               Integer taille) {
}
