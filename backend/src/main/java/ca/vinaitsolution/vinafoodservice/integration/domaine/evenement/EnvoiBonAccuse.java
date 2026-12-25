package ca.vinaitsolution.vinafoodservice.integration.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.UUID;

/**
 * L'API du fournisseur a accusé réception d'un bon (VF-92, EF-37 ; ADR 0206) : l'approvisionnement lève l'échec d'envoi éventuel de la
 * commande si ce bon (numéro d'avenant, 0 pour le bon d'origine) est encore en vigueur. Types neutres.
 */
public record EnvoiBonAccuse(LocataireId locataire, UUID commande, int avenant) implements EvenementDomaine {

    public EnvoiBonAccuse {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(commande, "commande");
    }
}
