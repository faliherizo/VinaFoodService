package ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.OperationsSynchroniseesRepository;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.OperationRecue;
import ca.vinaitsolution.vinafoodservice.synchronisation.infrastructure.persistance.depot.OperationSynchroniseeDepot;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Journal d'idempotence sous la RLS du tenant : insertion conditionnelle, jamais de mise à jour. */
@Component
public class OperationsSynchroniseesRepositoryAdaptateur implements OperationsSynchroniseesRepository {

    private final OperationSynchroniseeDepot depot;
    private final PorteeLocataire portee;

    public OperationsSynchroniseesRepositoryAdaptateur(OperationSynchroniseeDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional
    public boolean reserver(LocataireId locataire, OperationRecue operation) {
        portee.appliquer(locataire);
        return depot.reserver(locataire.valeur(), operation) == 1;
    }
}
