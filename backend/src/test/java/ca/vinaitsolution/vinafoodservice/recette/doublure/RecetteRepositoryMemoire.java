package ca.vinaitsolution.vinafoodservice.recette.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.MetsDejaExistant;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteIntrouvable;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Doublure du port d'écriture des recettes ; mêmes garanties que l'adaptateur JPA (suite de contrat) : mets unique dans le tenant
 * (nom normalisé), mise à jour conditionnée à la version lue. La recette est immuable : la doublure la conserve telle quelle.
 */
public final class RecetteRepositoryMemoire implements RecetteRepository {

    private final Map<List<Object>, Recette> recettes = new LinkedHashMap<>();

    @Override
    public void ajouter(Recette recette) {
        verifierMets(recette);
        recettes.put(cle(recette.locataire(), recette.id()), recette);
    }

    @Override
    public Optional<Recette> charger(LocataireId locataire, RecetteId recette) {
        return Optional.ofNullable(recettes.get(cle(locataire, recette)));
    }

    @Override
    public void mettreAJour(Recette recette, VersionAgregat versionLue) {
        Recette courante = charger(recette.locataire(), recette.id()).orElseThrow(RecetteIntrouvable::new);
        if (!courante.revision().version().equals(versionLue)) {
            throw courante.revision().concurrente();
        }
        verifierMets(recette);
        recettes.put(cle(recette.locataire(), recette.id()), recette);
    }

    /** Toutes les recettes, pour la doublure de lecture. */
    List<Recette> toutes() {
        return List.copyOf(recettes.values());
    }

    private void verifierMets(Recette recette) {
        String mets = recette.fiche().nom().normalise();
        if (recettes.values().stream().filter(autre -> autre.locataire().equals(recette.locataire()))
                .filter(autre -> !autre.id().equals(recette.id())).anyMatch(autre -> autre.fiche().nom().normalise().equals(mets))) {
            throw new MetsDejaExistant();
        }
    }

    private static List<Object> cle(LocataireId locataire, RecetteId recette) {
        return List.of(locataire, recette);
    }
}
