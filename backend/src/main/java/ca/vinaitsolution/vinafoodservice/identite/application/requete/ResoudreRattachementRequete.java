package ca.vinaitsolution.vinafoodservice.identite.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.application.vue.IdentiteExterneVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

public record ResoudreRattachementRequete(LocataireId locataire, IdentiteExterneVue identite) {
}
