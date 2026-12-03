package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.CompteAnnuaireDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.mappeur.AnnuairePersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Comptes d'annuaire sur Spring Data JPA (ADR 0009, ADR 0045), dans la portée du tenant. */
@Repository
public class CompteAnnuaireRepositoryAdaptateur implements CompteAnnuaireRepository {

    private final CompteAnnuaireDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public CompteAnnuaireRepositoryAdaptateur(CompteAnnuaireDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CompteAnnuaire> charger(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndUtilisateurId(locataire.valeur(), utilisateur.valeur()).map(AnnuairePersistanceMappeur::compte);
    }

    @Override
    @Transactional
    public Optional<CompteAnnuaire> chargerPourModification(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return depot.findVerrouilleByLocataireIdAndUtilisateurId(locataire.valeur(), utilisateur.valeur())
                .map(AnnuairePersistanceMappeur::compte);
    }

    @Override
    @Transactional
    public void enregistrer(CompteAnnuaire compte) {
        portee.appliquer(compte.locataire());
        entites.merge(AnnuairePersistanceMappeur.ligne(compte));
        entites.flush();
    }
}
