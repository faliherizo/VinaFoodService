package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

/**
 * Attestation de la réception par le chef, sur la version lue (EF-40) ; la case « J'atteste » doit être cochée. Avec le reliquat attendu
 * (VF-91), les quantités restantes le restent pour une réception suivante ; sinon, l'attestation solde la commande.
 */
public record AttesterReceptionCommande(LocataireId locataire, CommandeId commande, boolean atteste, VersionAgregat versionLue,
                                        Acteur auteur, boolean reliquatAttendu) {

    /** Attestation qui solde la commande (VF-10). */
    public AttesterReceptionCommande(LocataireId locataire, CommandeId commande, boolean atteste, VersionAgregat versionLue, Acteur auteur) {
        this(locataire, commande, atteste, versionLue, auteur, false);
    }
}
