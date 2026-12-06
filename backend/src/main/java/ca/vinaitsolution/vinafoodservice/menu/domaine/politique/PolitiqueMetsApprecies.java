package ca.vinaitsolution.vinafoodservice.menu.domaine.politique;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ContexteRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Proposition;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Recommandations;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDate;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RepasDuCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ServiceObserve;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Mets appréciés au site à cette période (EF-26) : à chaque service observé du même type de repas, à au plus {@value #SAISON_JOURS}
 * jours de la date du repas (toute année : la période), chaque mets reçoit un indice — sa part des portions servies parmi les mets du
 * même type offerts avec lui, multipliée par leur nombre (1 : part égale). Un mets du cycle dont un candidat du même type, observé au
 * moins {@value #SERVICES_MINIMUM} fois, dépasse l'indice d'au moins {@code 0,20} est proposé au remplacement, si les règles actives
 * l'admettent. Les jours d'événement sont laissés tels quels (ADR 0143).
 */
public final class PolitiqueMetsApprecies implements PolitiqueRecommandation {

    public static final CodeRecommandation CODE = new CodeRecommandation("mets-apprecies");
    static final int SAISON_JOURS = 28;
    static final int SERVICES_MINIMUM = 3;
    static final BigDecimal ECART_MINIMUM = new BigDecimal("0.20");
    private static final int ECHELLE = 2;
    private static final int JOURS_ANNEE = 365;

    @Override
    public CodeRecommandation code() {
        return CODE;
    }

    @Override
    public boolean exigeHistorique() {
        return true;
    }

    @Override
    public Recommandations recommander(ContexteRecommandation contexte) {
        List<Proposition> propositions = new ArrayList<>();
        Set<RepasDuCycle> vus = new HashSet<>();
        contexte.repasOrdinaires().stream().filter(repas -> vus.add(repas.repas())).forEach(repas -> {
            Map<RecetteId, Indice> indices = indices(contexte, repas);
            contexte.menus().choix(repas.repas()).forEach(mets -> Optional.ofNullable(indices.get(mets))
                    .filter(Indice::estFiable).flatMap(indice -> contexte.type(mets)
                            .flatMap(type -> meilleur(contexte, repas, new Remplace(mets, type, indice), indices)))
                    .ifPresent(propositions::add));
        });
        return new Recommandations(Recommandations.meilleures(propositions), List.of(),
                List.of(new Facteur("evenements", Long.toString(contexte.evenements())),
                        new Facteur("saisonJours", Integer.toString(SAISON_JOURS))));
    }

    /** Indice d'un mets à la période et nombre de services qui l'observent. */
    record Indice(BigDecimal valeur, int services) {

        boolean estFiable() {
            return services >= SERVICES_MINIMUM;
        }
    }

    private record Remplace(RecetteId mets, TypePlatId type, Indice indice) {
    }

    private static Optional<Proposition> meilleur(ContexteRecommandation contexte, RepasDate repas, Remplace remplace,
                                                  Map<RecetteId, Indice> indices) {
        List<RecetteId> choix = contexte.menus().choix(repas.repas());
        BigDecimal seuil = remplace.indice().valeur().add(ECART_MINIMUM);
        return contexte.candidats().getOrDefault(remplace.type(), List.of()).stream()
                .filter(candidat -> !choix.contains(candidat) && indices.containsKey(candidat) && indices.get(candidat).estFiable()
                        && indices.get(candidat).valeur().compareTo(seuil) >= 0)
                .map(candidat -> proposition(repas, remplace, candidat, indices.get(candidat)))
                .sorted(Comparator.comparing(Proposition::gain).reversed().thenComparing(Proposition::cle))
                .filter(proposition -> contexte.admission().admet(proposition.appliquer(contexte.menus()))).findFirst();
    }

    private static Proposition proposition(RepasDate repas, Remplace remplace, RecetteId candidat, Indice indice) {
        return new Proposition(CODE, repas, Optional.of(remplace.mets()), candidat, Optional.empty(),
                indice.valeur().subtract(remplace.indice().valeur()), List.of(new Facteur("saisonJours", Integer.toString(SAISON_JOURS)),
                new Facteur("indiceRemplace", remplace.indice().valeur().toPlainString()),
                new Facteur("indicePropose", indice.valeur().toPlainString()),
                new Facteur("servicesRemplace", Integer.toString(remplace.indice().services())),
                new Facteur("servicesPropose", Integer.toString(indice.services())), REGLES_RESPECTEES));
    }

    /** Indices des mets observés aux services du même type de repas, à la période du repas. */
    static Map<RecetteId, Indice> indices(ContexteRecommandation contexte, RepasDate repas) {
        Map<Service, List<ServiceObserve>> services = new HashMap<>();
        contexte.historique().stream().filter(observe -> observe.typeRepas().equals(repas.repas().typeRepas())
                        && memePeriode(observe.jour(), repas.date()) && contexte.type(observe.recette()).isPresent())
                .forEach(observe -> services.computeIfAbsent(new Service(observe.jour(), contexte.type(observe.recette()).orElseThrow()),
                        cle -> new ArrayList<>()).add(observe));
        Map<RecetteId, List<BigDecimal>> releves = new HashMap<>();
        services.values().stream().filter(offerts -> offerts.size() > 1).forEach(offerts -> releve(offerts, releves));
        Map<RecetteId, Indice> indices = new HashMap<>();
        releves.forEach((mets, valeurs) -> indices.put(mets, new Indice(valeurs.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(valeurs.size()), ECHELLE, RoundingMode.HALF_UP), valeurs.size())));
        return indices;
    }

    /** Un service observé, vu pour un type de plat : ses mets de ce type sont comparés entre eux. */
    private record Service(LocalDate jour, TypePlatId type) {
    }

    private static void releve(List<ServiceObserve> offerts, Map<RecetteId, List<BigDecimal>> releves) {
        BigDecimal total = offerts.stream().map(ServiceObserve::servies).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.signum() == 0) {
            return;
        }
        BigDecimal nombre = BigDecimal.valueOf(offerts.size());
        offerts.forEach(observe -> releves.computeIfAbsent(observe.recette(), cle -> new ArrayList<>())
                .add(observe.servies().multiply(nombre).divide(total, ECHELLE + 2, RoundingMode.HALF_UP)));
    }

    /** Même période : à au plus {@value #SAISON_JOURS} jours de la date visée, l'année ignorée. */
    static boolean memePeriode(LocalDate observe, LocalDate visee) {
        long ecart = Math.floorMod(ChronoUnit.DAYS.between(observe.withYear(visee.getYear()), visee), JOURS_ANNEE);
        return Math.min(ecart, JOURS_ANNEE - ecart) <= SAISON_JOURS;
    }
}
