package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.PhotosReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.CommandeFabrique;
import ca.vinaitsolution.vinafoodservice.approvisionnement.doublure.ReceptionCompleteRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.PhotosReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.ReceptionRepository;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

/** Contrat de la réception complète contre PostgreSQL réel, sous la RLS du tenant et ses déclencheurs (VF-91, ADR 0203). */
class ReceptionCompleteRepositoryAdaptateurTest extends IntegrationPostgres implements ReceptionCompleteRepositoryContrat {

    private final CommandeFabrique fabrique = new CommandeFabrique();

    @Autowired
    private ReceptionRepository receptions;

    @Autowired
    private ReceptionLecture lecture;

    @Autowired
    private PhotosReceptionRepository photos;

    @Autowired
    private PhotosReceptionLecture lecturePhotos;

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
    public PhotosReceptionRepository photos() {
        return photos;
    }

    @Override
    public PhotosReceptionLecture lecturePhotos() {
        return lecturePhotos;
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
