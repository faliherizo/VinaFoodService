package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Établit un avenant au bon envoyé : motif et nouvelles quantités de lignes de la commande (VF-92). */
public record EtablirAvenantCommande(LocataireId locataire, CommandeId commande, Demande demande, VersionAgregat versionLue, Acteur auteur) {

    /** Motif et lignes demandées, telles que reçues (validées par le gestionnaire et le domaine). */
    public record Demande(Optional<String> motif, List<Ligne> lignes) {

        public Demande {
            lignes = List.copyOf(lignes);
        }
    }

    /** Denrée de la commande et sa nouvelle quantité commandée (facultatives : leur absence est une erreur de champ). */
    public record Ligne(Optional<UUID> denree, Optional<BigDecimal> quantite) {
    }
}
