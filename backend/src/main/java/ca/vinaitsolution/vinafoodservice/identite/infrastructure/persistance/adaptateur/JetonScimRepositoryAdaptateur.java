package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.JetonScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.JetonScimRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EmpreinteJetonScim;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.JetonScimDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.JetonScimJpa;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/** Jeton SCIM du tenant sur Spring Data JPA (ADR 0009, ADR 0111) : une ligne par tenant, remplacée par fusion. */
@Repository
public class JetonScimRepositoryAdaptateur implements JetonScimRepository {

    private final JetonScimDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public JetonScimRepositoryAdaptateur(JetonScimDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<JetonScim> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findById(locataire.valeur())
                .map(ligne -> new JetonScim(locataire, new EmpreinteJetonScim(ligne.empreinte()), ligne.emisLe()));
    }

    @Override
    @Transactional
    public void remplacer(JetonScim jeton) {
        portee.appliquer(jeton.locataire());
        entites.merge(new JetonScimJpa(jeton.locataire().valeur(), jeton.empreinte().valeur(), jeton.emisLe()));
    }

    @Override
    @Transactional
    public void retirer(LocataireId locataire) {
        portee.appliquer(locataire);
        depot.findById(locataire.valeur()).ifPresent(depot::delete);
    }
}
