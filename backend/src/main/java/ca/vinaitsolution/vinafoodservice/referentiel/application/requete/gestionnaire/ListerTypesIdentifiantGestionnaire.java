package ca.vinaitsolution.vinafoodservice.referentiel.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.TypeIdentifiantLecture;
import ca.vinaitsolution.vinafoodservice.referentiel.application.requete.ListerTypesIdentifiantRequete;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.TypeIdentifiantVue;

import java.util.List;

public class ListerTypesIdentifiantGestionnaire {

    private final TypeIdentifiantLecture types;

    public ListerTypesIdentifiantGestionnaire(TypeIdentifiantLecture types) {
        this.types = types;
    }

    @ReferentielBorne
    public List<TypeIdentifiantVue> traiter(ListerTypesIdentifiantRequete requete) {
        return types.lister(requete.locataire(), requete.actifsSeulement());
    }
}
