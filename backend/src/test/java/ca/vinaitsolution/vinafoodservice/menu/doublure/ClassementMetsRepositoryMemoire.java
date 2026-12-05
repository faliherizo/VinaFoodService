package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ClassementsLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ClassementVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ClassementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ClassementMetsRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Doublure des classements des mets ; mêmes garanties que l'adaptateur JPA (suite de contrat). */
public final class ClassementMetsRepositoryMemoire implements ClassementMetsRepository, ClassementsLecture {

    private static final Revision JAMAIS = new Revision(VersionAgregat.INITIALE, Optional.<Acteur>empty(), Instant.EPOCH);

    private final Map<List<Object>, ClassementMets> classements = new HashMap<>();

    @Override
    public Optional<ClassementMets> charger(LocataireId locataire, RecetteId recette) {
        return Optional.ofNullable(classements.get(List.of(locataire, recette)));
    }

    @Override
    public void enregistrer(ClassementMets classement, VersionAgregat versionLue) {
        Revision courante = charger(classement.locataire(), classement.recette()).map(ClassementMets::revision).orElse(JAMAIS);
        if (!courante.version().equals(versionLue)) {
            throw courante.concurrente();
        }
        classements.put(List.of(classement.locataire(), classement.recette()), classement);
    }

    @Override
    public Map<RecetteId, ClassementMets> classements(LocataireId locataire, Set<RecetteId> recettes) {
        return recettes.stream().map(recette -> charger(locataire, recette)).flatMap(Optional::stream)
                .collect(Collectors.toMap(ClassementMets::recette, Function.identity()));
    }

    @Override
    public List<ClassementVue> familles(LocataireId locataire, Set<RecetteId> recettes) {
        return classements(locataire, recettes).values().stream()
                .map(classement -> new ClassementVue(classement.recette().valeur(),
                        classement.familles().familles().stream().map(FamilleId::valeur).collect(Collectors.toSet()),
                        classement.revision().version().numero()))
                .sorted(Comparator.comparing(ClassementVue::recetteId)).toList();
    }
}
