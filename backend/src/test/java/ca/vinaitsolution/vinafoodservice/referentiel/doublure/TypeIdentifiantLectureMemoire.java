package ca.vinaitsolution.vinafoodservice.referentiel.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.TypeIdentifiantLecture;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.TypeIdentifiantVue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Doublure de lecture : vues d'un seul tenant, déclaré à la construction. */
public final class TypeIdentifiantLectureMemoire implements TypeIdentifiantLecture {

    private final LocataireId locataire;
    private final List<TypeIdentifiantVue> vues = new ArrayList<>();

    public TypeIdentifiantLectureMemoire(LocataireId locataire) {
        this.locataire = locataire;
    }

    public static TypeIdentifiantVue vue(String code, String algorithme, Optional<String> parametre, boolean estActif) {
        return new TypeIdentifiantVue(UUID.randomUUID(), code, Map.of("fr-CA", code), "LOCATAIRE", algorithme, parametre,
                "MODEREE", 3, true, false, estActif, Optional.empty());
    }

    public TypeIdentifiantLectureMemoire avec(TypeIdentifiantVue vue) {
        vues.add(vue);
        return this;
    }

    @Override
    public List<TypeIdentifiantVue> lister(LocataireId demande, boolean actifsSeulement) {
        return vues.stream().filter(vue -> demande.equals(locataire))
                .filter(vue -> vue.estActif() || !actifsSeulement).toList();
    }
}
