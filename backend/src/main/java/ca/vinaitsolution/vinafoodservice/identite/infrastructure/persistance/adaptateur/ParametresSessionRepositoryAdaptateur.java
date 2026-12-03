package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresSessionRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DelaiInactivite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.DureeAbsolueSession;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.ParametresSessionDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.ParametresSessionJpa;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Paramètres de session du tenant sur Spring Data JPA (ADR 0009) ; une ligne par tenant, remplacée. */
@Repository
public class ParametresSessionRepositoryAdaptateur implements ParametresSessionRepository {

    private final ParametresSessionDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ParametresSessionRepositoryAdaptateur(ParametresSessionDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void enregistrer(ParametresSession parametres) {
        portee.appliquer(parametres.locataire());
        entites.merge(new ParametresSessionJpa(parametres.locataire().valeur(), parametres.inactivite().minutes(),
                parametres.dureeAbsolue().map(DureeAbsolueSession::minutes).orElse(null)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresSession> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findById(locataire.valeur())
                .map(ligne -> new ParametresSession(locataire, new DelaiInactivite(ligne.inactiviteMinutes()),
                        Optional.ofNullable(ligne.dureeAbsolueMinutes()).map(DureeAbsolueSession::new)));
    }
}
