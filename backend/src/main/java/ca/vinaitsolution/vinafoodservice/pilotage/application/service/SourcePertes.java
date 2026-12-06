package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.critere.CriteresFenetre;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ProductionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.MetsServiVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.PerteObjetVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueGraviteAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Periode;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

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
        CriteresFenetre fenetre = new CriteresFenetre(contexte.identifiants(), periode);
        List<MetsServiVue> servis = production.servis(contexte.locataire(), fenetre);
        List<PerteObjetVue> pertes = production.pertes(contexte.locataire(), fenetre);
        if (servis.size() > ProductionPilotage.FAITS_MAX || pertes.size() > ProductionPilotage.FAITS_MAX) {
            throw new IllegalStateException("au plus " + ProductionPilotage.FAITS_MAX + " agrégats de production par lecture");
        }
        Map<UUID, BigDecimal> serviesParSite = servis.stream().collect(Collectors.toMap(MetsServiVue::siteId, MetsServiVue::portions,
                BigDecimal::add));
        Map<UUID, BigDecimal> perduesParSite = pertes.stream().collect(Collectors.toMap(PerteObjetVue::siteId,
                perte -> perte.pertes().portions(), BigDecimal::add));
        return contexte.sites().stream().flatMap(site -> alerte(new Bilan(site, serviesParSite.getOrDefault(site.id(), BigDecimal.ZERO),
                perduesParSite.getOrDefault(site.id(), BigDecimal.ZERO)), periode, contexte).stream()).toList();
    }

    /** Portions servies et perdues d'un site sur la période. */
    private record Bilan(SitePilotageVue site, BigDecimal servies, BigDecimal perdues) {
    }

    private Optional<Alerte> alerte(Bilan bilan, Periode periode, ContexteAlertes contexte) {
        BigDecimal servies = bilan.servies();
        BigDecimal perdues = bilan.perdues();
        BigDecimal total = servies.add(perdues);
        if (total.signum() == 0) {
            return Optional.empty();
        }
        BigDecimal part = perdues.multiply(CENT).divide(total, 1, RoundingMode.HALF_UP);
        int seuil = contexte.seuil(type());
        return PolitiqueGraviteAlertes.selonEcart(part, seuil).map(gravite -> new Alerte(
                new Alerte.Constat(type(), gravite, contexte.aujourdhui().toString()), bilan.site().id(),
                new Alerte.Objet(NatureObjetAlerte.PERTES, bilan.site().id(), bilan.site().nom()), Optional.empty(),
                new FacteursAlerte().nombre(FacteursAlerte.PORTIONS_PERDUES, perdues).nombre(FacteursAlerte.PORTIONS_SERVIES, servies)
                        .nombre(FacteursAlerte.ECART_POURCENTAGE, part).entier(FacteursAlerte.SEUIL_POURCENTAGE, seuil)
                        .date(FacteursAlerte.PERIODE_DU, periode.debut()).date(FacteursAlerte.PERIODE_AU, periode.fin()).liste()));
    }
}
