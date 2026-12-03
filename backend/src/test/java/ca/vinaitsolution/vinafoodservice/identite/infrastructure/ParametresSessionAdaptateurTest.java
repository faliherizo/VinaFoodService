package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresSessionRepository;
import ca.vinaitsolution.vinafoodservice.identite.doublure.ParametresSessionContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des paramètres de session contre PostgreSQL réel (ADR 0009). */
class ParametresSessionAdaptateurTest extends IntegrationPostgres implements ParametresSessionContrat {

    @Autowired
    private ParametresSessionRepository parametres;

    @Override
    public ParametresSessionRepository parametres() {
        return parametres;
    }
}
