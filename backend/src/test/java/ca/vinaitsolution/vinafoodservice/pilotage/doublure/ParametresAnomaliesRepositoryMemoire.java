package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAnomaliesRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Paramètres des anomalies en mémoire, avec la même écriture conditionnelle à la version lue que l'adaptateur ; copies rendues. */
public class ParametresAnomaliesRepositoryMemoire implements ParametresAnomaliesRepository {

    private final Map<LocataireId, ParametresAnomalies> parametres = new HashMap<>();

    @Override
    public synchronized Optional<ParametresAnomalies> charger(LocataireId locataire) {
        return Optional.ofNullable(parametres.get(locataire)).map(ParametresAnomaliesRepositoryMemoire::copie);
    }

    @Override
    public synchronized void enregistrer(ParametresAnomalies nouveaux, VersionAgregat versionLue) {
        ParametresAnomalies courants = parametres.getOrDefault(nouveaux.locataire(), ParametresAnomalies.parDefaut(nouveaux.locataire()));
        if (!courants.revision().version().equals(versionLue)) {
            throw courants.revision().concurrente();
        }
        parametres.put(nouveaux.locataire(), copie(nouveaux));
    }

    private static ParametresAnomalies copie(ParametresAnomalies source) {
        return new ParametresAnomalies(source.locataire(), ParametresAnomalies.saisis(source.reglages()), source.revision());
    }
}
