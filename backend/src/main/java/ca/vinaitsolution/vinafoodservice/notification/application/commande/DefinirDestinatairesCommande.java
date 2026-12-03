package ca.vinaitsolution.vinafoodservice.notification.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Map;

public record DefinirDestinatairesCommande(LocataireId locataire, Map<String, List<String>> destinataires, Acteur auteur) {
}
