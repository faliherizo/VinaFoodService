package ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.ReleveLicences;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ReleveLicencesRepository;
import ca.vinaitsolution.vinafoodservice.locataire.infrastructure.persistance.depot.ReleveLicencesDepot;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Relevés des licences par JPA (ADR 0009, ADR 0114), dans la portée du tenant : l'idempotence est portée par la base
 * ({@code on conflict do nothing} sur la clé {@code (locataire_id, jour)}), atomique même entre deux instances concurrentes.
 */
@Repository
public class ReleveLicencesRepositoryAdaptateur implements ReleveLicencesRepository {

    private final ReleveLicencesDepot depot;
    private final PorteeLocataire portee;

    public ReleveLicencesRepositoryAdaptateur(ReleveLicencesDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional
    public boolean ajouter(ReleveLicences releve) {
        portee.appliquer(releve.locataire());
        return depot.ajouter(releve) == 1;
    }
}
