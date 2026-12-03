package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ParametresSession;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ParametresSessionRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Doublure des paramètres de session ; mêmes garanties que l'adaptateur (suite de contrat). */
public final class ParametresSessionMemoire implements ParametresSessionRepository {

    private final Map<LocataireId, ParametresSession> parTenant = new HashMap<>();

    @Override
    public void enregistrer(ParametresSession parametres) {
        parTenant.put(parametres.locataire(), parametres);
    }

    @Override
    public Optional<ParametresSession> charger(LocataireId locataire) {
        return Optional.ofNullable(parTenant.get(locataire));
    }
}
