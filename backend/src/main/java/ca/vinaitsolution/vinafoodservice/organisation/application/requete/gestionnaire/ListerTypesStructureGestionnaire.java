package ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.TypesStructure;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.ListerTypesStructureRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.TypeStructureVue;

import java.util.List;

/** Types de site ou de lieu de stockage du tenant (catalogue désigné pour l'usage), historique compris ; aucun sans désignation. */
public class ListerTypesStructureGestionnaire {

    private final TypesStructure types;

    public ListerTypesStructureGestionnaire(TypesStructure types) {
        this.types = types;
    }

    @ReferentielBorne
    public List<TypeStructureVue> traiter(ListerTypesStructureRequete requete) {
        return types.types(requete.locataire(), requete.usage());
    }
}
