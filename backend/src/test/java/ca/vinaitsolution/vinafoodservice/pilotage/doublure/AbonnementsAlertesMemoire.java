package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.AbonnementAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.AbonnementsAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Abonne;

import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Abonnements en mémoire (VF-50) : par tenant et par abonné ; un abonnement sans cible est retiré, comme ses lignes en base. */
public final class AbonnementsAlertesMemoire implements AbonnementsAlertesRepository {

    private final Map<LocataireId, Map<Abonne, AbonnementAlertes>> parTenant = new HashMap<>();

    @Override
    public AbonnementAlertes charger(LocataireId locataire, Abonne abonne) {
        return parTenant.getOrDefault(locataire, Map.of()).getOrDefault(abonne, AbonnementAlertes.aucun(locataire, abonne));
    }

    @Override
    public void remplacer(AbonnementAlertes abonnement, Acteur auteur, Instant le) {
        Map<Abonne, AbonnementAlertes> duTenant = parTenant.computeIfAbsent(abonnement.locataire(), cle -> new HashMap<>());
        if (abonnement.estVide()) {
            duTenant.remove(abonnement.abonne());
        } else {
            duTenant.put(abonnement.abonne(), abonnement);
        }
    }

    @Override
    public List<AbonnementAlertes> tous(LocataireId locataire) {
        return parTenant.getOrDefault(locataire, Map.of()).values().stream()
                .sorted(Comparator.comparing((AbonnementAlertes abonnement) -> abonnement.abonne().nature().name())
                        .thenComparing(abonnement -> abonnement.abonne().reference())).toList();
    }
}
