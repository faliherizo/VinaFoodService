package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ReglesLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RegleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.RegleComposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.exception.PlafondReglesAtteint;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.RegleCompositionRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleFigee;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypeSiteId;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Doublure des règles de composition ; mêmes garanties que l'adaptateur JPA (suite de contrat). */
public final class RegleCompositionRepositoryMemoire implements RegleCompositionRepository, ReglesLecture {

    private final Map<List<Object>, RegleComposition> regles = new HashMap<>();

    @Override
    public void ajouter(RegleComposition regle) {
        if (du(regle.locataire()).size() >= RegleComposition.PLAFOND) {
            throw new PlafondReglesAtteint();
        }
        regles.put(List.of(regle.locataire(), regle.id()), regle);
    }

    @Override
    public Optional<RegleComposition> charger(LocataireId locataire, RegleId regle) {
        return Optional.ofNullable(regles.get(List.of(locataire, regle)));
    }

    @Override
    public void enregistrer(RegleComposition regle, VersionAgregat versionLue) {
        RegleComposition courante = regles.get(List.of(regle.locataire(), regle.id()));
        if (!courante.revision().version().equals(versionLue)) {
            throw courante.revision().concurrente();
        }
        regles.put(List.of(regle.locataire(), regle.id()), regle);
    }

    @Override
    public List<RegleFigee> enVigueur(LocataireId locataire) {
        return du(locataire).stream().filter(regle -> regle.definition().estActive()).map(RegleComposition::figee).toList();
    }

    @Override
    public List<RegleVue> regles(LocataireId locataire) {
        return du(locataire).stream()
                .sorted(Comparator.comparing((RegleComposition regle) -> regle.definition().strategie())
                        .thenComparing(regle -> regle.id().valeur()))
                .map(regle -> new RegleVue(regle.id().valeur(), regle.definition().strategie().valeur(), regle.definition().parametres(),
                        regle.definition().severite(), regle.definition().estActive(), regle.revision().version().numero(),
                        regle.definition().portee().map(TypeSiteId::valeur)))
                .toList();
    }

    private List<RegleComposition> du(LocataireId locataire) {
        return regles.values().stream().filter(regle -> regle.locataire().equals(locataire)).toList();
    }
}
