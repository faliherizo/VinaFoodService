package ca.vinaitsolution.vinafoodservice.prevision.domaine.politique;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategieQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ConsommationRetenue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContexteQuantite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.QuantiteRecommandee;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Stratégie {@code consommation-observee} (VF-18, ADR 0138) : présences prévues × part du mets × portions servies par convive
 * observées au même repas du site ; l'écart entre ce qui a été servi et les présences réelles corrige ainsi la recommandation
 * suivante. Sous le minimum d'observations, elle se replie sur une portion par convive et le dit.
 */
public final class PolitiqueQuantitesConsommationObservee implements PolitiqueQuantites {

    @Override
    public CodeStrategieQuantites code() {
        return CodeStrategieQuantites.CONSOMMATION_OBSERVEE;
    }

    @Override
    public QuantiteRecommandee recommander(ContexteQuantite contexte) {
        Optional<BigDecimal> parConvive = contexte.consommation().parConvive(contexte.minimum());
        return contexte.quantite(code(), new ConsommationRetenue(parConvive, parConvive.isEmpty()));
    }
}
