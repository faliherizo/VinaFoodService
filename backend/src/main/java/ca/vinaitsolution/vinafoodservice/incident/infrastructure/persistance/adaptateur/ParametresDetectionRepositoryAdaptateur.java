package ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.incident.domaine.port.SeuilsDetectionRepository;
import ca.vinaitsolution.vinafoodservice.incident.domaine.valeur.SeuilsDetection;
import ca.vinaitsolution.vinafoodservice.incident.infrastructure.persistance.depot.SeuilsDetectionDepot;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.Optional;

/** Seuils de détection sur Spring Data JPA (ADR 0009), tenant appliqué (RLS). */
@Repository
public class SeuilsDetectionRepositoryAdaptateur implements SeuilsDetectionRepository {

    private final SeuilsDetectionDepot depot;
    private final PorteeLocataire portee;

    public SeuilsDetectionRepositoryAdaptateur(SeuilsDetectionDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SeuilsDetection> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur()).map(jpa -> new SeuilsDetection(jpa.seuil(), Duration.ofMinutes(jpa.fenetreMinutes())));
    }

    @Override
    @Transactional
    public void enregistrer(LocataireId locataire, SeuilsDetection seuils) {
        portee.appliquer(locataire);
        depot.enregistrer(locataire.valeur(), seuils.seuil(), (int) seuils.fenetre().toMinutes());
    }
}
