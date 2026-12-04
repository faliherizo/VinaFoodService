package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.TypesPrevision;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.TypePrevisionVue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Doublure en mémoire des types de la prévision : un catalogue désigné par tenant et par rôle (VF-16). */
public final class TypesPrevisionMemoire implements TypesPrevision {

    private record Cle(LocataireId locataire, String role) {
    }

    private final Map<Cle, List<TypePrevisionVue>> designes = new HashMap<>();

    public void designer(LocataireId locataire, String role, List<TypePrevisionVue> types) {
        designes.put(new Cle(locataire, role), List.copyOf(types));
    }

    @Override
    public Optional<List<TypePrevisionVue>> types(LocataireId locataire, String role) {
        return Optional.ofNullable(designes.get(new Cle(locataire, role)));
    }
}
