package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypePrevisionVue;

import java.util.List;
import java.util.Map;
import java.util.UUID;

class TypesPrevisionMemoireTest implements TypesPrevisionContrat {

    private final TypesPrevisionMemoire memoire = new TypesPrevisionMemoire();

    @Override
    public TypesPrevision types() {
        return memoire;
    }

    @Override
    public void designer(LocataireId locataire, String role, List<Valeur> valeurs) {
        memoire.designer(locataire, role, valeurs.stream().map(valeur -> new TypePrevisionVue(UUID.randomUUID(), valeur.code(),
                Map.of("fr-CA", valeur.code()), valeur.estEnVigueur())).toList());
    }
}
