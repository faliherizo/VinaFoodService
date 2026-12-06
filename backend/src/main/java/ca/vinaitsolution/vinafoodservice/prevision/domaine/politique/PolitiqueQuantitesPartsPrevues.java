package ca.vinaitsolution.vinafoodservice.prevision.domaine.politique;

import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.CodeStrategieQuantites;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ConsommationRetenue;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContexteQuantite;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.QuantiteRecommandee;

import java.util.Optional;

/**
 * Stratégie {@code parts-prevues} (VF-18) : une portion par convive, présences prévues × part du mets ; la consommation observée est
 * publiée mais non retenue.
 */
public final class PolitiqueQuantitesPartsPrevues implements PolitiqueQuantites {

    @Override
    public CodeStrategieQuantites code() {
        return CodeStrategieQuantites.PARTS_PREVUES;
    }

    @Override
    public QuantiteRecommandee recommander(ContexteQuantite contexte) {
        return contexte.quantite(code(), new ConsommationRetenue(Optional.empty(), false));
    }
}
