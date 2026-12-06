package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.application.port.MetsConnus;
import ca.vinaitsolution.vinafoodservice.prevision.application.vue.MetsConnuVue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.TypePlatId;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Doublure en mémoire du bottin vu de la prévision (VF-18) : nom et type des seuls mets actifs inscrits pour un tenant. */
public final class MetsConnusMemoire implements MetsConnus {

    private final Map<LocataireId, Map<RecetteId, MetsConnuVue>> mets = new HashMap<>();

    public MetsConnusMemoire connaitre(LocataireId locataire, RecetteId recette, String nom, TypePlatId type) {
        mets.computeIfAbsent(locataire, tenant -> new HashMap<>()).put(recette, new MetsConnuVue(nom, type));
        return this;
    }

    @Override
    public Map<RecetteId, MetsConnuVue> mets(LocataireId locataire, Set<RecetteId> recettes) {
        Map<RecetteId, MetsConnuVue> connus = mets.getOrDefault(locataire, Map.of());
        return recettes.stream().filter(connus::containsKey).collect(Collectors.toUnmodifiableMap(recette -> recette, connus::get));
    }
}
