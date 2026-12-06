package ca.vinaitsolution.vinafoodservice.synchronisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.OperationsSynchroniseesRepository;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationId;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationRecue;

import java.util.HashSet;
import java.util.Set;

/** Journal d'idempotence en mémoire, clé (tenant, opération). */
public final class OperationsSynchroniseesMemoire implements OperationsSynchroniseesRepository {

    private final Set<Cle> cles = new HashSet<>();

    private record Cle(LocataireId locataire, OperationId operation) {
    }

    @Override
    public boolean reserver(LocataireId locataire, OperationRecue operation) {
        return cles.add(new Cle(locataire, operation.id()));
    }

    /** Annule une réservation, comme l'annulation de l'unité de travail en base. */
    public void annuler(LocataireId locataire, OperationId operation) {
        cles.remove(new Cle(locataire, operation));
    }
}
