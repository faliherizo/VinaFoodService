package ca.vinaitsolution.vinafoodservice.integration.application.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.FraicheurComptableVue;

/** Port publié par le module integration à la finance (VF-27, maquette 18) : fraîcheur des données comptables du tenant. */
public interface DonneesComptables {

    FraicheurComptableVue fraicheur(LocataireId locataire);
}
