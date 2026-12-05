package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.ParametresNutrition;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.ParametresNutritionRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Doublure du port des paramètres de nutrition ; mêmes garanties que l'adaptateur JPA (suite de contrat) : absents avant la
 * première désignation (version 0), puis écrits seulement sur la version courante.
 */
public final class ParametresNutritionRepositoryMemoire implements ParametresNutritionRepository {

    private final Map<LocataireId, ParametresNutrition> parametres = new HashMap<>();

    @Override
    public Optional<ParametresNutrition> charger(LocataireId locataire) {
        return Optional.ofNullable(parametres.get(locataire));
    }

    @Override
    public void enregistrer(ParametresNutrition nouveaux, VersionAgregat versionLue) {
        ParametresNutrition courants = charger(nouveaux.locataire()).orElseGet(() -> ParametresNutrition.parDefaut(nouveaux.locataire()));
        if (!courants.revision().version().equals(versionLue)) {
            throw courants.revision().concurrente();
        }
        parametres.put(nouveaux.locataire(), nouveaux);
    }
}
