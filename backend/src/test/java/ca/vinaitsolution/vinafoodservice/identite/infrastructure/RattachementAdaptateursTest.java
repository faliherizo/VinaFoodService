package ca.vinaitsolution.vinafoodservice.identite.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.IdentiteExterneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.InvitationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.doublure.IdentiteFabrique;
import ca.vinaitsolution.vinafoodservice.identite.doublure.RattachementContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

/** Contrat des rattachements contre PostgreSQL réel (ADR 0009). */
class RattachementAdaptateursTest extends IntegrationPostgres implements RattachementContrat {

    @Autowired
    private IdentiteExterneRepository identites;

    @Autowired
    private InvitationRepository invitations;

    @Autowired
    private UtilisateurRepository utilisateurs;

    @Override
    public IdentiteExterneRepository identites() {
        return identites;
    }

    @Override
    public InvitationRepository invitations() {
        return invitations;
    }

    @Override
    public Utilisateur compte() {
        Utilisateur compte = IdentiteFabrique.utilisateur(new LocataireId(UUID.randomUUID()), "jtremblay");
        utilisateurs.ajouter(compte);
        return compte;
    }
}
