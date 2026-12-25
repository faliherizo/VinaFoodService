package ca.vinaitsolution.vinafoodservice.integration.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.UUID;

/**
 * L'envoi d'un bon par l'API du fournisseur est abandonné, ses essais épuisés (VF-92, EF-37 ; ADR 0206) : l'approvisionnement le
 * consigne sur la commande (« Envoi en échec ») si ce bon (numéro d'avenant, 0 pour le bon d'origine) est encore en vigueur. Types
 * neutres.
 */
public record EnvoiBonAbandonne(LocataireId locataire, UUID commande, int avenant) implements EvenementDomaine {

    public EnvoiBonAbandonne {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(commande, "commande");
    }
}
