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
 * Produits à utiliser en priorité (EF-47, VF-12) : lots en stock dont la péremption tombe aujourd'hui ou dans les N jours du seuil
 * (premier périmé, premier sorti). Facteurs : péremption, jours restants, seuil, quantité restante, unité, numéro du lot.
 */
public record SourceLotsPrioritaires(InventaireAlertesPilotage inventaire) implements SourceAlertes {

    public SourceLotsPrioritaires {
        Objects.requireNonNull(inventaire, "inventaire");
    }

    @Override
    public String code() {
        return "LOTS_PRIORITAIRES";
    }

    @Override
    public TypeAlerte type() {
        return TypeAlerte.UTILISER_EN_PRIORITE;
    }

    @Override
    public Set<String> permissions() {
        return Set.of(LECTURE_INVENTAIRE);
    }

    @Override
    public List<Alerte> alertes(ContexteAlertes contexte) {
        int seuil = contexte.seuil(type());
        Map<UUID, List<EcheanceAlerteVue>> lus = inventaire.lots(contexte.locataire(), new CriteresSurveillance.Echeances(
                contexte.identifiants(), contexte.aujourdhui().plusDays(seuil)));
        return AlertesEcheances.parSite(lus, contexte).filter(lot -> !lot.getValue().echeance().isBefore(contexte.aujourdhui()))
                .map(lot -> AlertesEcheances.alerte(new AlertesEcheances.Visee(type(), NatureObjetAlerte.LOT), lot.getValue(), contexte,
                        new AlertesEcheances.Lieu(lot.getKey(), AlertesEcheances.facteurs(lot.getValue(), FacteursAlerte.PEREMPTION,
                                contexte).entier(FacteursAlerte.SEUIL_JOURS, seuil).texte(FacteursAlerte.NUMERO_LOT, lot.getValue().repere()))))
                .toList();
    }
}
