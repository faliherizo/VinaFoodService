package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAlertesRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Paramètres des alertes en mémoire, avec la même écriture conditionnelle à la version lue que l'adaptateur ; copies rendues. */
public class ParametresAlertesRepositoryMemoire implements ParametresAlertesRepository {

    private final Map<LocataireId, ParametresAlertes> parametres = new HashMap<>();

    @Override
    public synchronized Optional<ParametresAlertes> charger(LocataireId locataire) {
        return Optional.ofNullable(parametres.get(locataire)).map(ParametresAlertesRepositoryMemoire::copie);
    }

    @Override
    public synchronized void enregistrer(ParametresAlertes nouveaux, VersionAgregat versionLue) {
        ParametresAlertes courants = parametres.getOrDefault(nouveaux.locataire(), ParametresAlertes.parDefaut(nouveaux.locataire()));
        if (!courants.revision().version().equals(versionLue)) {
            throw courants.revision().concurrente();
        }
        parametres.put(nouveaux.locataire(), copie(nouveaux));
    }

    private static ParametresAlertes copie(ParametresAlertes source) {
        return new ParametresAlertes(source.locataire(), source.configuration(), source.revision());
    }
}
