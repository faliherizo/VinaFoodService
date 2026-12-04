package ca.vinaitsolution.vinafoodservice.tarification.infrastructure;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ParametresTarificationRepository;
import ca.vinaitsolution.vinafoodservice.tarification.doublure.ParametresTarificationRepositoryContrat;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat du dépôt des paramètres de tarification contre PostgreSQL : écriture conditionnelle sur la version lue (ADR 0040). */
class ParametresTarificationRepositoryAdaptateurTest extends IntegrationPostgres implements ParametresTarificationRepositoryContrat {

    @Autowired
    private ParametresTarificationRepository parametres;

    @Override
    public ParametresTarificationRepository parametres() {
        return parametres;
    }
}
