package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AccusesAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AccusesAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AccuseAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot.AccusesAlertesDepot;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.enregistrement.DerniereDecisionEnregistrement;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.AccuseAlerteJpa;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Accusés des alertes en ajout seul (SELECT, INSERT), et l'état que leur dernier accusé donne à chaque clé. */
@Repository
public class AccusesAlertesAdaptateur implements AccusesAlertesRepository, AccusesAlertesLecture {

    private final AccusesAlertesDepot depot;
    private final PorteeLocataire portee;

    public AccusesAlertesAdaptateur(AccusesAlertesDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(LocataireId locataire, AccuseAlerte accuse) {
        portee.appliquer(locataire);
        depot.save(new AccuseAlerteJpa(new AccuseAlerteJpa.Cle(locataire.valeur(), accuse.id()),
                new AccuseAlerteJpa.Accuse(accuse.cible().cle(), accuse.cible().site(), accuse.etat().name(), accuse.motif().orElse(null)),
                new AccuseAlerteJpa.Trace(accuse.auteur().sujet(), accuse.le())));
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "≤ 20 000 clés d'alerte")
    public Map<String, EtatAlerte> etats(LocataireId locataire, Set<String> cles) {
        if (cles.size() > CLES_MAX) {
            throw new IllegalArgumentException("au plus " + CLES_MAX + " clés d'alerte par lecture : " + cles.size());
        }
        if (cles.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        return depot.derniers(locataire.valeur(), cles).stream()
                .collect(Collectors.toMap(DerniereDecisionEnregistrement::cle, dernier -> EtatAlerte.valueOf(dernier.decision())));
    }
}
