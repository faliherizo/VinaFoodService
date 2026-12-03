package ca.vinaitsolution.vinafoodservice.incident.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.SeuilsDetectionRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.SeuilsDetection;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Seuils en mémoire, même contrat que l'adaptateur JPA. */
public final class SeuilsDetectionMemoire implements SeuilsDetectionRepository {

    private final Map<LocataireId, SeuilsDetection> seuils = new HashMap<>();

    @Override
    public Optional<SeuilsDetection> charger(LocataireId locataire) {
        return Optional.ofNullable(seuils.get(locataire));
    }

    @Override
    public void enregistrer(LocataireId locataire, SeuilsDetection valeurs) {
        seuils.put(locataire, valeurs);
    }
}
