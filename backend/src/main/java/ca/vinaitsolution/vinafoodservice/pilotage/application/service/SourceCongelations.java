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
 * Date limite du registre de congélation (EF-47, EF-44) : produits encore au congélateur dont la date limite est passée ou tombe
 * dans les N jours du seuil. Facteurs : date limite, jours restants, seuil, quantité restante, unité (absente : portions).
 */
public record SourceCongelations(InventaireAlertesPilotage inventaire) implements SourceAlertes {

    public SourceCongelations {
        Objects.requireNonNull(inventaire, "inventaire");
    }

    @Override
    public String code() {
        return "CONGELATIONS";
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
        int seuil = contexte.seuil(type());
        Map<UUID, List<EcheanceAlerteVue>> lus = inventaire.congelations(contexte.locataire(), new CriteresSurveillance.Echeances(
                contexte.identifiants(), contexte.aujourdhui().plusDays(seuil)));
        return AlertesEcheances.parSite(lus, contexte)
                .map(congelation -> AlertesEcheances.alerte(new AlertesEcheances.Visee(type(), NatureObjetAlerte.CONGELATION),
                        congelation.getValue(), contexte, new AlertesEcheances.Lieu(congelation.getKey(), AlertesEcheances.facteurs(
                                congelation.getValue(), FacteursAlerte.DATE_LIMITE, contexte).entier(FacteursAlerte.SEUIL_JOURS, seuil))))
                .toList();
    }
}
