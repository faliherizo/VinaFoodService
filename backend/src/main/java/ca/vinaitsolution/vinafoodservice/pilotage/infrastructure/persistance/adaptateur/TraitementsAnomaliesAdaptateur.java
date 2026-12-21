package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.TraitementsAnomaliesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.TraitementsAnomaliesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TraitementAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot.TraitementsAnomaliesDepot;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.enregistrement.DerniereDecisionEnregistrement;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.TraitementAnomalieJpa;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Traitements des anomalies en ajout seul (SELECT, INSERT), et l'état que leur dernier traitement donne à chaque clé. */
@Repository
public class TraitementsAnomaliesAdaptateur implements TraitementsAnomaliesRepository, TraitementsAnomaliesLecture {

    private final TraitementsAnomaliesDepot depot;
    private final PorteeLocataire portee;

    public TraitementsAnomaliesAdaptateur(TraitementsAnomaliesDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(LocataireId locataire, TraitementAnomalie traitement) {
        portee.appliquer(locataire);
        depot.save(new TraitementAnomalieJpa(new TraitementAnomalieJpa.Cle(locataire.valeur(), traitement.id()),
                new TraitementAnomalieJpa.Decision(traitement.cible().cle(), traitement.cible().site(), traitement.decision().name(),
                        traitement.motif().orElse(null)),
                new TraitementAnomalieJpa.Trace(traitement.auteur().sujet(), traitement.le())));
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 20 000 clés d'anomalie")
    public Map<String, EtatAnomalie> etats(LocataireId locataire, Set<String> cles) {
        if (cles.size() > CLES_MAX) {
            throw new IllegalArgumentException("au plus " + CLES_MAX + " clés d'anomalie par lecture : " + cles.size());
        }
        if (cles.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return depot.derniers(locataire.valeur(), cles).stream()
                .collect(Collectors.toMap(DerniereDecisionEnregistrement::cle, dernier -> EtatAnomalie.valueOf(dernier.decision())));
    }
}
