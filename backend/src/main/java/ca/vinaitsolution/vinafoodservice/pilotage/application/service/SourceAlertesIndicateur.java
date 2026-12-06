package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AlerteVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.GraviteAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.MesureIndicateur;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Indicateur « Alertes » du tableau de bord (EF-47, EF-60) : alertes actives (nouvelles ou vues) des sites comptés, chaque type sous
 * les permissions de sa source. Facteurs : le nombre d'alertes de chaque gravité. Une source indisponible rend la mesure partielle
 * (« au moins »).
 */
public record SourceAlertesIndicateur(CalculAlertes calcul) implements SourceIndicateur {

    public SourceAlertesIndicateur {
        Objects.requireNonNull(calcul, "calcul");
    }

    @Override
    public MesureIndicateur mesurer(DemandeMesure demande) {
        ResultatAlertes resultat = calcul.alertesDesSites(demande.locataire(), demande.sites());
        List<AlerteVue> actives = resultat.alertes().stream().filter(vue -> vue.etat().estActive()).toList();
        Map<UUID, BigDecimal> parSite = demande.sites().stream().collect(Collectors.toMap(Function.identity(), site ->
                BigDecimal.valueOf(actives.stream().filter(vue -> vue.alerte().siteId().equals(site)).count())));
        List<MesureIndicateur.Facteur> facteurs = Arrays.stream(GraviteAlerte.values()).map(gravite -> new MesureIndicateur.Facteur(
                gravite.name(), BigDecimal.valueOf(actives.stream().filter(vue -> vue.alerte().gravite() == gravite).count()))).toList();
        return new MesureIndicateur(new MesureIndicateur.Valeurs(Optional.of(BigDecimal.valueOf(actives.size())), Optional.empty(),
                !resultat.indisponibles().isEmpty()), facteurs, parSite);
    }
}
