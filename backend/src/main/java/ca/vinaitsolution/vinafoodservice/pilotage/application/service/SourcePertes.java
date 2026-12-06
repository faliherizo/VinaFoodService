package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ProductionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.MetsServiVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueGraviteAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Écart significatif des pertes (EF-47, VF-13) : part des portions perdues parmi les portions servies ou perdues au site sur les
 * sept derniers jours, d'au moins le seuil du tenant en pourcentage (critique au double). Repère : le jour. Facteurs : portions
 * perdues et servies, part, seuil, période.
 */
public record SourcePertes(ProductionPilotage production) implements SourceAlertes {

    static final int JOURS = 7;
    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    public SourcePertes {
        Objects.requireNonNull(production, "production");
    }

    @Override
    public String code() {
        return "PERTES";
    }

    @Override
    public TypeAlerte type() {
        return TypeAlerte.ECART;
    }

    @Override
    public Set<String> permissions() {
        return Set.of(LECTURE_PRODUCTION);
    }

    @Override
    public List<Alerte> alertes(ContexteAlertes contexte) {
        Periode periode = new Periode(contexte.aujourdhui().minusDays(JOURS - 1L), contexte.aujourdhui());
        CriteresFenetre fenetre = new CriteresFenetre(Set.of(contexte.site().id()), periode);
        BigDecimal servies = production.servis(contexte.locataire(), fenetre).stream().map(MetsServiVue::portions)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal perdues = production.pertes(contexte.locataire(), fenetre).stream().map(perte -> perte.pertes().portions())
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal total = servies.add(perdues);
        if (total.signum() == 0) {
            return List.of();
        }
        BigDecimal part = perdues.multiply(CENT).divide(total, 1, RoundingMode.HALF_UP);
        int seuil = contexte.seuil(type());
        return PolitiqueGraviteAlertes.selonEcart(part, seuil).map(gravite -> new Alerte(
                new Alerte.Constat(type(), gravite, contexte.aujourdhui().toString()), contexte.site().id(),
                new Alerte.Objet(NatureObjetAlerte.PERTES, contexte.site().id(), contexte.site().nom()), Optional.empty(),
                new FacteursAlerte().nombre(FacteursAlerte.PORTIONS_PERDUES, perdues).nombre(FacteursAlerte.PORTIONS_SERVIES, servies)
                        .nombre(FacteursAlerte.ECART_POURCENTAGE, part).entier(FacteursAlerte.SEUIL_POURCENTAGE, seuil)
                        .date(FacteursAlerte.PERIODE_DU, periode.debut()).date(FacteursAlerte.PERIODE_AU, periode.fin()).liste()))
                .stream().toList();
    }
}
