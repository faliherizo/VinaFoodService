package ca.vinaitsolution.vinafoodservice.synchronisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.OperationsSynchroniseesRepository;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationId;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationRecue;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Journal d'idempotence en mémoire, clé (tenant, opération), avec l'instant de réception de chaque clé. */
public final class OperationsSynchroniseesMemoire implements OperationsSynchroniseesRepository {

    private final Map<Cle, Instant> cles = new HashMap<>();

    private record Cle(LocataireId locataire, OperationId operation) {
    }

    @Override
    public boolean reserver(LocataireId locataire, OperationRecue operation) {
        return cles.putIfAbsent(new Cle(locataire, operation.id()), operation.recueLe()) == null;
    }

    @Override
    public int purger(LocataireId locataire, Instant avant, int borne) {
        List<Cle> anciennes = cles.entrySet().stream()
                .filter(entree -> entree.getKey().locataire().equals(locataire) && entree.getValue().isBefore(avant))
                .sorted(Map.Entry.comparingByValue(Comparator.naturalOrder())).limit(borne).map(Map.Entry::getKey).toList();
        anciennes.forEach(cles::remove);
        return anciennes.size();
    }

    /** Annule une réservation, comme l'annulation de l'unité de travail en base. */
    public void annuler(LocataireId locataire, OperationId operation) {
        cles.remove(new Cle(locataire, operation));
    }
}
