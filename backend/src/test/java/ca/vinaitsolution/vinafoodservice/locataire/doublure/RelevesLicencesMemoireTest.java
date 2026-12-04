package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.application.port.ReleveLicencesLecture;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ReleveLicencesRepository;

import java.util.UUID;

/** La doublure des relevés des licences respecte le contrat de l'adaptateur PostgreSQL. */
class RelevesLicencesMemoireTest implements RelevesLicencesContrat {

    private final RelevesLicencesMemoire memoire = new RelevesLicencesMemoire();

    @Override
    public ReleveLicencesRepository releves() {
        return memoire;
    }

    @Override
    public ReleveLicencesLecture lecture() {
        return memoire;
    }

    @Override
    public LocataireId tenantInscrit() {
        return new LocataireId(UUID.randomUUID());
    }
}
