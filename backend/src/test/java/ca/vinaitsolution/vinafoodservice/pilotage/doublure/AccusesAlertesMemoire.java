package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.AccusesAlertesLecture;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AccusesAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.AccuseAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAlerte;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Accusés en mémoire, en ajout seul ; l'état d'une clé est celui de son dernier accusé (instant, puis identifiant). */
public class AccusesAlertesMemoire implements AccusesAlertesRepository, AccusesAlertesLecture {

    public final List<AccuseAlerte> ajoutes = new ArrayList<>();
    private final Map<LocataireId, List<AccuseAlerte>> parTenant = new HashMap<>();

    @Override
    public synchronized void ajouter(LocataireId locataire, AccuseAlerte accuse) {
        ajoutes.add(accuse);
        parTenant.computeIfAbsent(locataire, cle -> new ArrayList<>()).add(accuse);
    }

    @Override
    public synchronized Map<String, EtatAlerte> etats(LocataireId locataire, Set<String> cles) {
        if (cles.size() > CLES_MAX) {
            throw new IllegalArgumentException("au plus " + CLES_MAX + " clés d'alerte par lecture : " + cles.size());
        }
        Map<String, EtatAlerte> etats = new HashMap<>();
        parTenant.getOrDefault(locataire, List.of()).stream().filter(accuse -> cles.contains(accuse.cible().cle()))
                .sorted(Comparator.comparing(AccuseAlerte::le).thenComparing(AccuseAlerte::id))
                .forEach(accuse -> etats.put(accuse.cible().cle(), accuse.etat()));
        return etats;
    }
}
