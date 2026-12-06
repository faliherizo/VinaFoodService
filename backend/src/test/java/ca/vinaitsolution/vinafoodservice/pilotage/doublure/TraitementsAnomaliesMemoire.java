package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.TraitementsAnomaliesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.TraitementsAnomaliesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TraitementAnomalie;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Traitements d'anomalies en mémoire, en ajout seul ; l'état d'une clé est la décision de son dernier traitement. */
public class TraitementsAnomaliesMemoire implements TraitementsAnomaliesRepository, TraitementsAnomaliesLecture {

    public final List<TraitementAnomalie> ajoutes = new ArrayList<>();
    private final Map<LocataireId, List<TraitementAnomalie>> parTenant = new HashMap<>();

    @Override
    public synchronized void ajouter(LocataireId locataire, TraitementAnomalie traitement) {
        ajoutes.add(traitement);
        parTenant.computeIfAbsent(locataire, cle -> new ArrayList<>()).add(traitement);
    }

    @Override
    public synchronized Map<String, EtatAnomalie> etats(LocataireId locataire, Set<String> cles) {
        if (cles.size() > CLES_MAX) {
            throw new IllegalArgumentException("au plus " + CLES_MAX + " clés d'anomalie par lecture : " + cles.size());
        }
        Map<String, EtatAnomalie> etats = new HashMap<>();
        parTenant.getOrDefault(locataire, List.of()).stream().filter(traitement -> cles.contains(traitement.cible().cle()))
                .sorted(Comparator.comparing(TraitementAnomalie::le).thenComparing(TraitementAnomalie::id))
                .forEach(traitement -> etats.put(traitement.cible().cle(), traitement.decision()));
        return etats;
    }
}
