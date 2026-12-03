package ca.vinaitsolution.vinafoodservice.retention.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.domaine.entite.DureesRetention;
import ca.vinaitsolution.vinafoodservice.retention.domaine.port.DureesRetentionRepository;

import java.util.HashMap;
import java.util.Map;

/** Politiques en mémoire, même contrat que l'adaptateur JPA. */
public final class DureesRetentionMemoire implements DureesRetentionRepository {

    private final Map<LocataireId, DureesRetention> parTenant = new HashMap<>();

    @Override
    public DureesRetention charger(LocataireId locataire) {
        return parTenant.getOrDefault(locataire, DureesRetention.aucune(locataire));
    }

    @Override
    public void enregistrer(DureesRetention politique) {
        parTenant.put(politique.locataire(), politique);
    }
}
