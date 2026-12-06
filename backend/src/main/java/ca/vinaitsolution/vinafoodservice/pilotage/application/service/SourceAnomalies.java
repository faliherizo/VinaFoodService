package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AnomalieVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.EtatAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PermissionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Alertes « Anomalie » (VF-31, EF-63 → EF-47) : chaque anomalie encore à examiner, détectée sur les N derniers jours (seuil du
 * tenant), devient une alerte qui mène à l'écran des anomalies ; sa gravité est celle de l'anomalie, ses facteurs en tête le type
 * d'anomalie. Elle alimente ainsi la carte « Alertes » du tableau de bord.
 */
public class SourceAnomalies implements SourceAlertes {

    private final CalculAnomalies calcul;

    public SourceAnomalies(CalculAnomalies calcul) {
        this.calcul = Objects.requireNonNull(calcul, "calcul");
    }

    @Override
    public String code() {
        return "anomalies";
    }

    @Override
    public TypeAlerte type() {
        return TypeAlerte.ANOMALIE;
    }

    @Override
    public Set<String> permissions() {
        return Set.of(PermissionPilotage.LIRE_ANOMALIES.code());
    }

    @Override
    public List<Alerte> alertes(ContexteAlertes contexte) {
        return calcul.anomaliesDesSites(contexte.locataire(), contexte.sites(), contexte.aujourdhui().minusDays(contexte.seuil(type()) - 1L))
                .stream().filter(vue -> vue.etat() == EtatAnomalie.A_EXAMINER).map(AnomalieVue::anomalie).map(this::alerte).toList();
    }

    private Alerte alerte(Anomalie anomalie) {
        List<Alerte.Facteur> facteurs = new ArrayList<>();
        facteurs.add(new Alerte.Facteur("TYPE_ANOMALIE", anomalie.type().name()));
        facteurs.addAll(anomalie.facteurs());
        return new Alerte(new Alerte.Constat(type(), anomalie.gravite(), anomalie.type().name()), anomalie.siteId(),
                new Alerte.Objet(NatureObjetAlerte.ANOMALIE, anomalie.identifiant(), anomalie.objet().nom()), Optional.of(anomalie.jour()),
                facteurs);
    }
}
