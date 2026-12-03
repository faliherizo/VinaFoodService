package ca.vinaitsolution.vinafoodservice.audit.application.commande;

import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

public record JournaliserModificationCommande(LocataireId locataire, Modification modification) {
}
