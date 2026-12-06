package ca.vinaitsolution.vinafoodservice.prevision.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.ParametresPopularite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.port.ParametresPopulariteRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Doublure en mémoire des paramètres de la popularité, versionnés (VF-17). */
public final class ParametresPopulariteMemoire implements ParametresPopulariteRepository {

    private final Map<LocataireId, ParametresPopularite> parametres = new HashMap<>();

    @Override
    public Optional<ParametresPopularite> charger(LocataireId locataire) {
        return Optional.ofNullable(parametres.get(locataire)).map(ParametresPopulariteMemoire::copie);
    }

    @Override
    public void enregistrer(ParametresPopularite nouveaux, VersionAgregat versionLue) {
        ParametresPopularite courants = parametres.getOrDefault(nouveaux.locataire(), ParametresPopularite.parDefaut(nouveaux.locataire()));
        if (!courants.revision().version().equals(versionLue)) {
            throw courants.revision().concurrente();
        }
        parametres.put(nouveaux.locataire(), copie(nouveaux));
    }

    private static ParametresPopularite copie(ParametresPopularite source) {
        return new ParametresPopularite(source.locataire(), source.reglage(), source.revision());
    }
}
