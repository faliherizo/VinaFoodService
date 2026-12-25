package ca.vinaitsolution.vinafoodservice.integration.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.Objects;
import java.util.UUID;

/** L'API du fournisseur a accusé réception d'un bon (VF-92, EF-37 ; ADR 0206) : l'approvisionnement lève l'échec d'envoi éventuel de la commande. Types neutres. */
public record EnvoiBonAccuse(LocataireId locataire, UUID commande) implements EvenementDomaine {

    public EnvoiBonAccuse {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(commande, "commande");
    }
}
