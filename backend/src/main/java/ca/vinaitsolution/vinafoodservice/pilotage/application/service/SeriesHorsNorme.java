package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ValeurRepasPilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.politique.PolitiqueEcartRobuste;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Alerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Anomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NatureObjetAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Écarts hors norme d'une série de valeurs par repas (EF-63) : chaque valeur d'un jour examiné est comparée, par le score robuste
 * (ADR 0155), aux valeurs du même repas sur les J jours qui la précèdent. Facteurs : valeur, médiane, dispersion, score, seuil,
 * intervalle admis, observations, fenêtre.
 */
final class SeriesHorsNorme {

    static final String REPERE = "norme";

    private SeriesHorsNorme() {
    }

    /** Ce qu'il faut pour écrire une anomalie : la nature de la donnée, le contexte, le site examiné et les libellés des repas. */
    record Cadre(NatureObjetAnomalie nature, ContexteDetection contexte, UUID site, Map<UUID, String> libelles) {
    }

    /** Écarts de chaque site du contexte, à partir des valeurs lues pour tous les sites en une fois. */
    static List<Anomalie> detecterParSite(Map<UUID, List<ValeurRepasPilotageVue>> lues, NatureObjetAnomalie nature,
                                          ContexteDetection contexte) {
        return contexte.sites().stream().flatMap(site -> detecter(lues.getOrDefault(site.id(), List.of()), new Cadre(nature, contexte,
                site.id(), contexte.references().libelles())).stream()).toList();
    }

    static List<Anomalie> detecter(List<ValeurRepasPilotageVue> valeurs, Cadre cadre) {
        BigDecimal seuil = BigDecimal.valueOf(cadre.contexte().reglage().seuil(), 1);
        Map<UUID, NavigableMap<LocalDate, BigDecimal>> parRepas = valeurs.stream().collect(Collectors.groupingBy(
                ValeurRepasPilotageVue::typeRepasId, Collectors.toMap(ValeurRepasPilotageVue::jour, ValeurRepasPilotageVue::valeur,
                        BigDecimal::add, TreeMap::new)));
        List<Anomalie> anomalies = new ArrayList<>();
        parRepas.forEach((repas, serie) -> serie.forEach((jour, valeur) -> {
            if (cadre.contexte().fenetre().examine(jour)) {
                List<BigDecimal> historique = List.copyOf(serie.subMap(jour.minusDays(cadre.contexte().reglage().fenetre()), true, jour,
                        false).values());
                PolitiqueEcartRobuste.evaluer(historique, valeur, seuil)
                        .ifPresent(ecart -> anomalies.add(anomalie(cadre, new Jalon(repas, jour), ecart, seuil)));
            }
        }));
        return anomalies;
    }

    /** Repas et jour de la valeur hors norme. */
    private record Jalon(UUID repas, LocalDate jour) {
    }

    private static Anomalie anomalie(Cadre cadre, Jalon jalon, PolitiqueEcartRobuste.Ecart ecart, BigDecimal seuil) {
        ContexteDetection contexte = cadre.contexte();
        PolitiqueEcartRobuste.Norme norme = ecart.norme();
        List<Alerte.Facteur> facteurs = new FacteursAnomalie()
                .nombre("VALEUR", ecart.valeur()).nombre("MEDIANE", norme.mediane()).nombre("DISPERSION", norme.dispersion())
                .nombre("SCORE_ROBUSTE", ecart.score()).nombre("SEUIL_SCORE", seuil).nombre("BORNE_BASSE", norme.borneBasse())
                .nombre("BORNE_HAUTE", norme.borneHaute()).entier("OBSERVATIONS", norme.observations())
                .entier("FENETRE_JOURS", contexte.reglage().fenetre()).liste();
        String cle = ObjetsSaisis.cleRepas(cadre.site(), jalon.jour(), jalon.repas());
        return new Anomalie(new Anomalie.Constat(TypeAnomalie.ECART_HORS_NORME, PolitiqueEcartRobuste.gravite(ecart, seuil),
                REPERE), cadre.site(), ObjetsSaisis.objet(cadre.nature(), cle, cadre.libelles()), jalon.jour(), facteurs,
                cadre.nature().faussees());
    }
}
