package ca.vinaitsolution.vinafoodservice.tarification.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;

import java.math.BigDecimal;

/** Nouveau prix convenu d'un article du fournisseur du contrat, sur la version lue du contrat (EF-43). */
public record ConvenirPrixCommande(LocataireId locataire, ContratId contrat, Saisie saisie, VersionAgregat versionLue, Acteur auteur) {

    /** Code produit du fournisseur, prix et tolérance, tels que saisis. */
    public record Saisie(String codeProduit, BigDecimal prix, BigDecimal tolerance) {
    }
}
