package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/** Modification d'un groupe par le répertoire (SCIM {@code PATCH /Groups/{id}}) : opérations appliquées dans l'ordre. Journalisée. */
public record ModifierGroupeProvisionneCommande(LocataireId locataire, GroupeProvisionneId groupe, List<Operation> operations,
                                                Acteur auteur) {

    public ModifierGroupeProvisionneCommande {
        operations = List.copyOf(operations);
    }

    /** Nature d'une opération sur un groupe. */
    public enum Nature { AJOUTER_MEMBRES, RETIRER_MEMBRES, REMPLACER_MEMBRES, RENOMMER, CHANGER_IDENTIFIANT_EXTERNE }

    /** Une opération : membres visés (opérations sur les membres) ou nouvelle valeur (nom, identifiant externe ; nulle : retiré). */
    public record Operation(Nature nature, List<UUID> membres, String valeur) {

        public Operation {
            Objects.requireNonNull(nature, "nature");
            membres = List.copyOf(membres);
        }
    }
}
