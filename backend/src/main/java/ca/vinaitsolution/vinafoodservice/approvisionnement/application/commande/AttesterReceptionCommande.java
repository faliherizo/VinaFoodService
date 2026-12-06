package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

/** Attestation de la réception par le chef, sur la version lue (EF-40) ; la case « J'atteste » doit être cochée. */
public record AttesterReceptionCommande(LocataireId locataire, CommandeId commande, boolean atteste, VersionAgregat versionLue,
                                        Acteur auteur) {
}
