package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresSurveillance;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.SurplusPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.EcheanceAlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Surplus disponibles (EF-47, EF-45, VF-13) : surplus de production du site encore utilisables aujourd'hui, d'au moins N portions.
 * Facteurs : date limite, jours restants, portions, seuil en portions.
 */
public record SourceSurplus(SurplusPilotage surplus) implements SourceAlertes {

    public SourceSurplus {
        Objects.requireNonNull(surplus, "surplus");
    }

    @Override
    public String code() {
        return "SURPLUS";
    }

    @Override
    public TypeAlerte type() {
        return TypeAlerte.SURPLUS;
    }

    @Override
    public Set<String> permissions() {
        return Set.of(LECTURE_PRODUCTION);
    }

    @Override
    public List<Alerte> alertes(ContexteAlertes contexte) {
        int seuil = contexte.seuil(type());
        Map<UUID, List<EcheanceAlerteVue>> lus = surplus.utilisables(contexte.locataire(), new CriteresSurveillance.Echeances(
                contexte.identifiants(), contexte.aujourdhui()));
        return AlertesEcheances.parSite(lus, contexte)
                .filter(disponible -> disponible.getValue().quantite().compareTo(AlertesEcheances.seuil(seuil)) >= 0)
                .map(disponible -> AlertesEcheances.alerte(new AlertesEcheances.Visee(type(), NatureObjetAlerte.SURPLUS),
                        disponible.getValue(), contexte, new AlertesEcheances.Lieu(disponible.getKey(), facteurs(disponible.getValue(),
                                seuil, contexte)))).toList();
    }

    private static FacteursAlerte facteurs(EcheanceAlerteVue disponible, int seuil, ContexteAlertes contexte) {
        return new FacteursAlerte().date(FacteursAlerte.DATE_LIMITE, disponible.echeance())
                .entier(FacteursAlerte.JOURS_RESTANTS, ChronoUnit.DAYS.between(contexte.aujourdhui(), disponible.echeance()))
                .nombre(FacteursAlerte.PORTIONS, disponible.quantite()).entier(FacteursAlerte.SEUIL_PORTIONS, seuil);
    }
}
