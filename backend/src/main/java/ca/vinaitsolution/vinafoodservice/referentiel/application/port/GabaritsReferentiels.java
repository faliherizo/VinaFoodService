package ca.vinaitsolution.vinafoodservice.referentiel.application.port;

import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.GabaritVue;

import java.util.Optional;

/**
 * Gabarits de référentiels proposés à un tenant neuf (VF-00b, ADR 0106) : des types de catalogues et leurs valeurs initiales,
 * que le tenant modifie ensuite. Le code ne contient aucune de ces valeurs (ADR 0005).
 */
public interface GabaritsReferentiels {

    Optional<GabaritVue> charger(String code);
}
