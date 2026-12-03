package ca.vinaitsolution.vinafoodservice.incident.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.RapportVue;

import java.util.UUID;

public record CloreEvenementCommande(LocataireId locataire, UUID evenement, RapportVue rapport) {
}
