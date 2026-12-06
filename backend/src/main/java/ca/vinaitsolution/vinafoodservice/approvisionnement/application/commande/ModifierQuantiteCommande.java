package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;

/** Quantité commandée d'une denrée d'un brouillon, en unités de commande, sur la version lue. */
public record ModifierQuantiteCommande(LocataireId locataire, CommandeId commande, Ligne ligne, VersionAgregat versionLue,
                                       Acteur auteur) {

    /** Denrée de la ligne et quantité saisie (absente : refus par champ). */
    public record Ligne(DenreeId denree, BigDecimal quantite) {
    }
}
