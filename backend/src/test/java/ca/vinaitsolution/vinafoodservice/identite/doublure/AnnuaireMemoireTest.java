package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CorrespondanceGroupeRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.DefiSecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.PlageReseauRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.SecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;

/** Les doublures de l'annuaire et du second facteur respectent le contrat de leurs ports (LSP). */
class AnnuaireMemoireTest implements AnnuaireRepositoriesContrat {

    private final AnnuaireMemoire annuaire = new AnnuaireMemoire();
    private final SecondFacteurMemoire facteurs = new SecondFacteurMemoire();
    private final CompteAnnuaireMemoire comptes = new CompteAnnuaireMemoire();
    private final IdentiteMemoire identite = new IdentiteMemoire();

    @Override
    public ParametresAnnuaireRepository parametres() {
        return annuaire;
    }

    @Override
    public CorrespondanceGroupeRepository correspondances() {
        return annuaire;
    }

    @Override
    public PlageReseauRepository plages() {
        return annuaire;
    }

    @Override
    public AttributionAnnuaireRepository attributions() {
        return annuaire;
    }

    @Override
    public CompteAnnuaireRepository comptes() {
        return comptes;
    }

    @Override
    public SecondFacteurRepository facteurs() {
        return facteurs;
    }

    @Override
    public DefiSecondFacteurRepository defis() {
        return facteurs;
    }

    @Override
    public UtilisateurRepository utilisateurs() {
        return identite;
    }

    @Override
    public RoleRepository roles() {
        return identite;
    }
}
