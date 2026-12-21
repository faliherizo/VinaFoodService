package ca.vinaitsolution.vinafoodservice.integration.infrastructure;

import ca.vinaitsolution.vinafoodservice.integration.application.port.CoffreSecrets;
import ca.vinaitsolution.vinafoodservice.integration.doublure.CoffreSecretsContrat;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.secret.adaptateur.CoffreSecretsLocalAdaptateur;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Coffre du poste (VF-61, ADR 0188) : contrat du port ; la version précédente sous {@code <tenant>/<référence>@precedente}. */
class CoffreSecretsLocalAdaptateurTest implements CoffreSecretsContrat {

    @Override
    public CoffreSecrets coffre(List<Depot> depots) {
        Map<String, String> secrets = new HashMap<>();
        depots.forEach(depot -> {
            String cle = depot.locataire().valeur() + "/" + depot.reference();
            secrets.put(cle, depot.courante());
            depot.precedente().ifPresent(precedente -> secrets.put(cle + "@precedente", precedente));
        });
        return new CoffreSecretsLocalAdaptateur(secrets);
    }
}
