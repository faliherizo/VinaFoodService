package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.IdentiteExterneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.InvitationRepository;

import java.util.UUID;

class RattachementMemoireTest implements RattachementContrat {

    private final RattachementMemoire memoire = new RattachementMemoire();

    @Override
    public IdentiteExterneRepository identites() {
        return memoire;
    }

    @Override
    public InvitationRepository invitations() {
        return memoire;
    }

    @Override
    public Utilisateur compte() {
        return IdentiteFabrique.utilisateur(new LocataireId(UUID.randomUUID()), "jtremblay");
    }
}
