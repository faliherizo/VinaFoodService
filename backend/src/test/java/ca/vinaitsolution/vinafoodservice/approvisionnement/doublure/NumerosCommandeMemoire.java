package ca.vinaitsolution.vinafoodservice.approvisionnement.doublure;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.NumerosCommandeRepository;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.HashMap;
import java.util.Map;

/** Compteur des numéros en mémoire, par tenant et par année. */
public final class NumerosCommandeMemoire implements NumerosCommandeRepository {

    private final Map<Map.Entry<LocataireId, Integer>, Integer> derniers = new HashMap<>();

    @Override
    public int prochain(LocataireId locataire, int annee) {
        return derniers.merge(Map.entry(locataire, annee), 1, Integer::sum);
    }
}
