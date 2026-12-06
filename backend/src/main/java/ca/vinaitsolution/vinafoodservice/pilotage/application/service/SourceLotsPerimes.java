package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSurveillance;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.InventaireAlertesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EcheanceAlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Date limite dépassée d'un lot (EF-47, VF-12) : lots encore en stock dont la péremption est passée, toujours critiques. Facteurs :
 * péremption, jours restants (négatifs), quantité restante, unité, numéro du lot.
 */
public record SourceLotsPerimes(InventaireAlertesPilotage inventaire) implements SourceAlertes {

    public SourceLotsPerimes {
        Objects.requireNonNull(inventaire, "inventaire");
    }

    @Override
    public String code() {
        return "LOTS_PERIMES";
    }

    @Override
    public TypeAlerte type() {
        return TypeAlerte.DATE_LIMITE;
    }

    @Override
    public Set<String> permissions() {
        return Set.of(LECTURE_INVENTAIRE);
    }

    @Override
    public List<Alerte> alertes(ContexteAlertes contexte) {
        Map<UUID, List<EcheanceAlerteVue>> lus = inventaire.lots(contexte.locataire(), new CriteresSurveillance.Echeances(
                contexte.identifiants(), contexte.aujourdhui().minusDays(1)));
        return AlertesEcheances.parSite(lus, contexte)
                .map(lot -> AlertesEcheances.alerte(new AlertesEcheances.Visee(type(), NatureObjetAlerte.LOT), lot.getValue(), contexte,
                        new AlertesEcheances.Lieu(lot.getKey(), AlertesEcheances.facteurs(lot.getValue(), FacteursAlerte.PEREMPTION,
                                contexte).texte(FacteursAlerte.NUMERO_LOT, lot.getValue().repere())))).toList();
    }
}
