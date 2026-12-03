package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.SujetDejaInscrit;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.UtilisateurDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.mappeur.IdentitePersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Repository
public class UtilisateurRepositoryAdaptateur implements UtilisateurRepository {

    private final UtilisateurDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public UtilisateurRepositoryAdaptateur(UtilisateurDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Utilisateur utilisateur) {
        portee.appliquer(utilisateur.locataire());
        try {
            entites.persist(IdentitePersistanceMappeur.enregistrement(utilisateur));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, SujetDejaInscrit::new);
        }
    }

    @Override
    @Transactional
    public void mettreAJour(Utilisateur utilisateur) {
        portee.appliquer(utilisateur.locataire());
        entites.merge(IdentitePersistanceMappeur.enregistrement(utilisateur));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Utilisateur> charger(LocataireId locataire, UtilisateurId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(IdentitePersistanceMappeur::utilisateur);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Utilisateur> parSujet(LocataireId locataire, SujetUtilisateur sujet) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndSujet(locataire.valeur(), sujet.valeur()).map(IdentitePersistanceMappeur::utilisateur);
    }

    @Override
    @Transactional(readOnly = true)
    public long compterActifs(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.countByLocataireIdAndEstActifTrue(locataire.valeur());
    }
}
