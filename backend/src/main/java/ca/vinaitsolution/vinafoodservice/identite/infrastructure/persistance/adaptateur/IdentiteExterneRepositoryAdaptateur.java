package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.IdentiteExterneVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.identite.application.port.IdentitesExternesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.RattachementLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.IdentiteExterneRattacheeVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.IdentiteExterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.IdentiteDejaRattachee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.IdentiteExterneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentiteExterneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.ReferenceExterne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.IdentiteExterneDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.UtilisateurDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.IdentiteExterneJpa;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.mappeur.IdentiteExterneMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Rattachements sur Spring Data JPA ; l'unicité (tenant, émetteur, sujet) tranche les rattachements concurrents. */
@Repository
public class IdentiteExterneRepositoryAdaptateur implements IdentiteExterneRepository, IdentitesExternesLecture, RattachementLecture {

    private final IdentiteExterneDepot depot;
    private final UtilisateurDepot utilisateurs;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public IdentiteExterneRepositoryAdaptateur(IdentiteExterneDepot depot, UtilisateurDepot utilisateurs, EntityManager entites,
                                               PorteeLocataire portee) {
        this.depot = depot;
        this.utilisateurs = utilisateurs;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(IdentiteExterne identite) {
        portee.appliquer(identite.locataire());
        try {
            entites.persist(new IdentiteExterneJpa(identite));
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, IdentiteDejaRattachee::new);
        }
    }

    @Override
    @Transactional
    public void retirer(IdentiteExterne identite) {
        portee.appliquer(identite.locataire());
        depot.deleteById(identite.id().valeur());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<IdentiteExterne> charger(LocataireId locataire, IdentiteExterneId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(IdentiteExterneMappeur::identite);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<IdentiteExterne> parReference(LocataireId locataire, ReferenceExterne reference) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndEmetteurAndSujetExterne(locataire.valeur(), reference.emetteur(), reference.sujet())
                .map(IdentiteExterneMappeur::identite);
    }

    @Override
    @ReferentielBorne
    @Transactional(readOnly = true)
    public List<IdentiteExterneRattacheeVue> duCompte(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return depot.findFirst200ByLocataireIdAndUtilisateurIdOrderBySujetExterne(locataire.valeur(), utilisateur.valeur()).stream()
                .map(IdentiteExterneMappeur::vue).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> sujetDuCompte(LocataireId locataire, IdentiteExterneVue identite) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndEmetteurAndSujetExterne(locataire.valeur(), identite.emetteur(), identite.sujet())
                .flatMap(ligne -> utilisateurs.findByLocataireIdAndId(locataire.valeur(), ligne.utilisateurId()))
                .map(compte -> compte.sujet());
    }
}
