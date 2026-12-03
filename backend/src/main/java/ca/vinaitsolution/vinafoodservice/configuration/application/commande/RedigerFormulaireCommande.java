package ca.vinaitsolution.vinafoodservice.configuration.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.SaisieChampVue;

import java.util.List;
import java.util.UUID;

public record RedigerFormulaireCommande(LocataireId locataire, UUID formulaire, List<SaisieChampVue> champs, Acteur auteur) {
}
