package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresQuantitesRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Doublure en mémoire des paramètres des quantités recommandées, versionnés (VF-18). */
public final class ParametresQuantitesMemoire implements ParametresQuantitesRepository {

    private final Map<LocataireId, ParametresQuantites> parametres = new HashMap<>();

    @Override
    public Optional<ParametresQuantites> charger(LocataireId locataire) {
        return Optional.ofNullable(parametres.get(locataire)).map(ParametresQuantitesMemoire::copie);
    }

    @Override
    public void enregistrer(ParametresQuantites nouveaux, VersionAgregat versionLue) {
        ParametresQuantites courants = parametres.getOrDefault(nouveaux.locataire(), ParametresQuantites.parDefaut(nouveaux.locataire()));
        if (!courants.revision().version().equals(versionLue)) {
            throw courants.revision().concurrente();
        }
        parametres.put(nouveaux.locataire(), copie(nouveaux));
    }

    private static ParametresQuantites copie(ParametresQuantites source) {
        return new ParametresQuantites(source.locataire(), source.reglage(), source.revision());
    }
}
