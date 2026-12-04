package ca.vinaitsolution.vinafoodservice.tarification.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.ParametresTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ParametresTarificationRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Doublure du port des paramètres de tarification ; mêmes garanties que l'adaptateur JPA (suite de contrat) : absents avant le
 * premier enregistrement (version 0), puis écrits seulement sur la version courante.
 */
public final class ParametresTarificationRepositoryMemoire implements ParametresTarificationRepository {

    private final Map<LocataireId, ParametresTarification> parametres = new HashMap<>();

    @Override
    public Optional<ParametresTarification> charger(LocataireId locataire) {
        return Optional.ofNullable(parametres.get(locataire));
    }

    @Override
    public void enregistrer(ParametresTarification nouveaux, VersionAgregat versionLue) {
        ParametresTarification courants = charger(nouveaux.locataire())
                .orElseGet(() -> ParametresTarification.parDefaut(nouveaux.locataire()));
        if (!courants.revision().version().equals(versionLue)) {
            throw courants.revision().concurrente();
        }
        parametres.put(nouveaux.locataire(), nouveaux);
    }
}
