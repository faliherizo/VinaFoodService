package ca.vinaitsolution.vinafoodservice.commun.infrastructure.web;

import io.micrometer.common.KeyValue;
import io.micrometer.common.KeyValues;
import org.springframework.http.server.observation.DefaultServerRequestObservationConvention;
import org.springframework.http.server.observation.ServerRequestObservationContext;
import org.springframework.stereotype.Component;

/**
 * SLI par tenant (ST-12 b, règle 1) : chaque requête HTTP mesurée porte l'étiquette {@code locataire} posée par
 * {@link ContexteJournalFiltre} après l'authentification ; {@code aucun} pour une requête anonyme ou refusée avant. Le nombre de
 * tenants est borné : la cardinalité reste maîtrisée. Aucune autre donnée de la requête n'est ajoutée.
 */
@Component
public class ConventionRequetesParLocataire extends DefaultServerRequestObservationConvention {

    public static final String ETIQUETTE = "locataire";
    public static final String ATTRIBUT = "vinafood.locataire";
    static final String AUCUN = "aucun";

    @Override
    public KeyValues getLowCardinalityKeyValues(ServerRequestObservationContext contexte) {
        Object locataire = contexte.getCarrier().getAttribute(ATTRIBUT);
        return super.getLowCardinalityKeyValues(contexte).and(KeyValue.of(ETIQUETTE, locataire instanceof String valeur ? valeur : AUCUN));
    }
}
