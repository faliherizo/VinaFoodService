package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CommandeFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ReceptionRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.ReceptionRepository;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat des réceptions contre PostgreSQL réel, sous la RLS du tenant et ses déclencheurs (VF-10). */
class ReceptionRepositoryAdaptateurTest extends IntegrationPostgres implements ReceptionRepositoryContrat {

    private final CommandeFabrique fabrique = new CommandeFabrique();

    @Autowired
    private ReceptionRepository receptions;

    @Autowired
    private ReceptionLecture lecture;

    @Autowired
    private CommandeRepository commandes;

    @Override
    public ReceptionRepository receptions() {
        return receptions;
    }

    @Override
    public ReceptionLecture lecture() {
        return lecture;
    }

    @Override
    public CommandeRepository commandes() {
        return commandes;
    }

    @Override
    public CommandeFabrique fabrique() {
        return fabrique;
    }
}
