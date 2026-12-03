package ca.vinaitsolution.vinafoodservice.organisation.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.TypeInstallationVue;

import java.util.List;

/** Types d'installation du tenant : valeurs du catalogue qu'il a désigné (MT-04) ; vide si aucun n'est désigné. */
public interface TypesInstallation {

    @ReferentielBorne
    List<TypeInstallationVue> types(LocataireId locataire);
}
