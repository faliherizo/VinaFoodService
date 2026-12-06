package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;

import java.util.UUID;

/** Filtres de la liste des commandes : site, fournisseur, état ; page et taille. */
public record CommandesDemande(UUID siteId, UUID fournisseurId, EtatCommandeFournisseur etat, Integer page, Integer taille) {
}
