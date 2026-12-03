package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.LienReinitialisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.LienReinitialisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.LienReinitialisationDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.mappeur.ConnexionLocaleMappeur;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Liens de réinitialisation (empreinte seule) sur Spring Data JPA, dans la portée du tenant ; consommation par suppression. */
@Repository
public class LienReinitialisationRepositoryAdaptateur implements LienReinitialisationRepository {

    private final LienReinitialisationDepot depot;
    private final PorteeLocataire portee;

    public LienReinitialisationRepositoryAdaptateur(LienReinitialisationDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void remplacer(LienReinitialisation lien) {
        portee.appliquer(lien.locataire());
        depot.purgerEchus(lien.locataire().valeur(), lien.emisLe());
        depot.remplacer(lien);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LienReinitialisation> parEmpreinte(LocataireId locataire, String empreinte) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndEmpreinte(locataire.valeur(), empreinte).map(ConnexionLocaleMappeur::lien);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<LienReinitialisation> duCompte(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndUtilisateurId(locataire.valeur(), utilisateur.valeur()).map(ConnexionLocaleMappeur::lien);
    }

    @Override
    @Transactional
    public boolean consommer(LienReinitialisation lien) {
        portee.appliquer(lien.locataire());
        return depot.consommer(lien.locataire().valeur(), lien.empreinte()) == 1;
    }
}
