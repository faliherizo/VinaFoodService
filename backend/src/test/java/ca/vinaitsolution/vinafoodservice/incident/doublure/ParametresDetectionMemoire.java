package ca.vinaitsolution.vinafoodservice.incident.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.incident.domaine.entite.ParametresDetection;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.ParametresDetectionRepository;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Règles en mémoire, même contrat que l'adaptateur JPA : écriture conditionnelle sur la version lue (copies). */
public final class ParametresDetectionMemoire implements ParametresDetectionRepository {

    private final Map<LocataireId, ParametresDetection> parametres = new HashMap<>();

    @Override
    public Optional<ParametresDetection> charger(LocataireId locataire) {
        return Optional.ofNullable(parametres.get(locataire)).map(ParametresDetectionMemoire::copie);
    }

    @Override
    public void enregistrer(ParametresDetection nouveaux, VersionAgregat versionLue) {
        Revision courante = Optional.ofNullable(parametres.get(nouveaux.locataire())).map(ParametresDetection::revision)
                .orElseGet(() -> new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH));
        if (!courante.version().equals(versionLue)) {
            throw courante.concurrente();
        }
        parametres.put(nouveaux.locataire(), copie(nouveaux));
    }

    private static ParametresDetection copie(ParametresDetection origine) {
        return new ParametresDetection(origine.locataire(), origine.reglages(), origine.revision());
    }
}
