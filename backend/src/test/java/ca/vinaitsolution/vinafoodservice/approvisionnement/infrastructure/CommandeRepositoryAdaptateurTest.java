package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CommandeLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CommandeFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CommandeRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des commandes contre PostgreSQL réel, sous la RLS du tenant (VF-09). */
class CommandeRepositoryAdaptateurTest extends IntegrationPostgres implements CommandeRepositoryContrat {

    private final CommandeFabrique fabrique = new CommandeFabrique();

    @Autowired
    private CommandeRepository commandes;

    @Autowired
    private CommandeLecture lecture;

    @Override
    public CommandeRepository commandes() {
        return commandes;
    }

    @Override
    public CommandeLecture lecture() {
        return lecture;
    }

    @Override
    public CommandeFabrique fabrique() {
        return fabrique;
    }
}
