package ca.vinaitsolution.vinafoodservice.incident.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.incident.application.vue.RubriquesVue;

import java.util.UUID;

public record CompleterRubriquesCommande(LocataireId locataire, UUID evenement, RubriquesVue rubriques) {
}
