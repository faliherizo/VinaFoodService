package ca.vinaitsolution.vinafoodservice.prevision.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.requete.ListerTypesPrevisionRequete;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypePrevisionVue;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypesPrevisionVue;

import java.util.List;

/** Types de repas, de travaux et d'événements que le tenant a désignés pour la prévision (VF-16). */
public class ListerTypesPrevisionGestionnaire {

    private final TypesPrevision types;

    public ListerTypesPrevisionGestionnaire(TypesPrevision types) {
        this.types = types;
    }

    @ReferentielBorne
    public TypesPrevisionVue traiter(ListerTypesPrevisionRequete requete) {
        return new TypesPrevisionVue(types(requete, TypesPrevision.ROLE_REPAS), types(requete, TypesPrevision.ROLE_TRAVAUX),
                types(requete, TypesPrevision.ROLE_EVENEMENT));
    }

    private List<TypePrevisionVue> types(ListerTypesPrevisionRequete requete, String role) {
        return types.types(requete.locataire(), role).orElseGet(List::of);
    }
}
