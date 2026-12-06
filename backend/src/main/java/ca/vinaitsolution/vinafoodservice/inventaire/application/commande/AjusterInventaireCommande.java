package ca.vinaitsolution.vinafoodservice.inventaire.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MotifId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.QuantiteSaisie;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.util.Optional;

/** Ajustement motivé de l'inventaire d'un site (VF-11, CA-5) : un mouvement de plus au journal, jamais une réécriture. */
public record AjusterInventaireCommande(LocataireId locataire, SiteId site, Saisie saisie, Acteur auteur) {

    /** Saisie telle que reçue ; une absence est refusée sur son champ. */
    public record Saisie(Optional<DenreeId> denree, QuantiteSaisie quantite, Optional<MotifId> motif, Optional<String> commentaire) {
    }
}
