package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des accès contre les adaptateurs Spring Data JPA / Hibernate et PostgreSQL réel (ADR 0009). */
class IdentiteAdaptateursTest extends IntegrationPostgres implements IdentiteRepositoryContrat {

    @Autowired
    private RoleRepository roles;

    @Autowired
    private UtilisateurRepository utilisateurs;

    @Autowired
    private AttributionRepository attributions;

    @Override
    public RoleRepository roles() {
        return roles;
    }

    @Override
    public UtilisateurRepository utilisateurs() {
        return utilisateurs;
    }

    @Override
    public AttributionRepository attributions() {
        return attributions;
    }
}
