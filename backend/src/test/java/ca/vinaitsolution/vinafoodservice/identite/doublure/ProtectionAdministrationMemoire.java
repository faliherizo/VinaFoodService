package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ProtectionAdministration;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.ProtectionAdministrationRepository;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/** Doublure de la protection de l'administration (ENF-10) ; mêmes garanties que l'adaptateur (suite de contrat). */
public final class ProtectionAdministrationMemoire implements ProtectionAdministrationRepository {

    private final Map<LocataireId, ProtectionAdministration> parTenant = new HashMap<>();

    @Override
    public Optional<ProtectionAdministration> charger(LocataireId locataire) {
        return Optional.ofNullable(parTenant.get(locataire));
    }

    @Override
    public void enregistrer(ProtectionAdministration protection) {
        parTenant.put(protection.locataire(), protection);
    }
}
