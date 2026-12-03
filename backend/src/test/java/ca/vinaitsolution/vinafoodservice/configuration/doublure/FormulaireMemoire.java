package ca.vinaitsolution.vinafoodservice.configuration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.Formulaire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.CodeFormulaireDejaUtilise;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.FormulaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.FormulaireRepository;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.FormulaireId;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Formulaires en mémoire, même contrat que l'adaptateur JPA. */
public final class FormulaireMemoire implements FormulaireRepository {

    private final Map<FormulaireId, Formulaire> formulaires = new LinkedHashMap<>();

    @Override
    public void ajouter(Formulaire formulaire) {
        if (lister(formulaire.locataire()).stream().anyMatch(existant -> existant.identite().code().equals(formulaire.identite().code()))) {
            throw new CodeFormulaireDejaUtilise();
        }
        formulaires.put(formulaire.id(), formulaire);
    }

    @Override
    public Optional<Formulaire> charger(LocataireId locataire, FormulaireId formulaire) {
        return Optional.ofNullable(formulaires.get(formulaire)).filter(trouve -> trouve.locataire().equals(locataire));
    }

    @Override
    public void mettreAJour(Formulaire formulaire) {
        charger(formulaire.locataire(), formulaire.id()).orElseThrow(FormulaireIntrouvable::new);
        formulaires.put(formulaire.id(), formulaire);
    }

    @Override
    public List<Formulaire> lister(LocataireId locataire) {
        return formulaires.values().stream().filter(formulaire -> formulaire.locataire().equals(locataire))
                .sorted(Comparator.comparing(formulaire -> formulaire.identite().code())).limit(MAXIMUM).toList();
    }
}
