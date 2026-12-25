package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CanalEnvoi;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;

/** Consigne le sort de l'envoi d'un bon par un canal (VF-92) : échec définitif, ou accusé du fournisseur. */
public record ConsignerSortEnvoiCommande(LocataireId locataire, CommandeId commande, CanalEnvoi canal, boolean estReussi) {

    public ConsignerSortEnvoiCommande {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(commande, "commande");
        Objects.requireNonNull(canal, "canal");
    }
}
