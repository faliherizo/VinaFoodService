package ca.vinaitsolution.vinafoodservice.organisation.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.TypeStructureVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;

import java.util.List;

/** Types de site ou de lieu de stockage du tenant : valeurs du catalogue qu'il a désigné pour l'usage ; vide si aucun ne l'est. */
public interface TypesStructure {

    @ReferentielBorne
    List<TypeStructureVue> types(LocataireId locataire, UsageCatalogue usage);
}
