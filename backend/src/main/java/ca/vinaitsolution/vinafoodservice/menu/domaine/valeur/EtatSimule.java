package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * État simulé après une suite de variations (ADR 0151) : choix de chaque repas de la période, variations des présences dans leur
 * ordre, facteur de prix de chaque denrée et part fixée de chaque mets. Immuable : une variation rend un nouvel état.
 */
public record EtatSimule(Map<RepasDate, List<RecetteId>> choix, List<VariationPresences> presences, Map<UUID, BigDecimal> prix,
                         Map<RecetteId, BigDecimal> parts) {

    public EtatSimule {
        choix = Collections.unmodifiableMap(new LinkedHashMap<>(choix));
        presences = List.copyOf(presences);
        prix = Map.copyOf(prix);
        parts = Map.copyOf(parts);
    }

    /** Le cycle tel qu'il est sur la période. */
    public static EtatSimule initial(DonneesSimulation.Cycle cycle) {
        Map<RepasDate, List<RecetteId>> choix = new LinkedHashMap<>();
        cycle.repas().forEach(repas -> choix.put(repas, cycle.menus().choix(repas.repas())));
        return new EtatSimule(choix, List.of(), Map.of(), Map.of());
    }

    /** L'état après une variation de plus. */
    public EtatSimule avec(Variation variation) {
        return switch (variation) {
            case RemplacementMets remplacement -> new EtatSimule(remplacer(remplacement), presences, prix, parts);
            case VariationPresences variee -> new EtatSimule(choix, ajouter(variee), prix, parts);
            case VariationPrix variee -> new EtatSimule(choix, presences, avecPrix(variee), parts);
            case VariationPart variee -> new EtatSimule(choix, presences, prix, avecPart(variee));
        };
    }

    private Map<RepasDate, List<RecetteId>> remplacer(RemplacementMets remplacement) {
        Map<RepasDate, List<RecetteId>> apres = new LinkedHashMap<>();
        choix.forEach((repas, mets) -> apres.put(repas, remplacement.vise(repas.repas()) ? remplacement.appliquer(mets) : mets));
        return apres;
    }

    private List<VariationPresences> ajouter(VariationPresences variee) {
        List<VariationPresences> apres = new ArrayList<>(presences);
        apres.add(variee);
        return apres;
    }

    private Map<UUID, BigDecimal> avecPrix(VariationPrix variee) {
        Map<UUID, BigDecimal> apres = new HashMap<>(prix);
        apres.merge(variee.denree(), variee.facteur(), BigDecimal::multiply);
        return apres;
    }

    private Map<RecetteId, BigDecimal> avecPart(VariationPart variee) {
        Map<RecetteId, BigDecimal> apres = new HashMap<>(parts);
        apres.put(variee.mets(), variee.part());
        return apres;
    }

    /** Présences du repas : la prévision (zéro sans prévision), puis chaque variation dans son ordre ; entier, jamais négatif. */
    public int presences(RepasDate repas, PresencesPrevues prevues) {
        BigDecimal valeur = BigDecimal.valueOf(prevues.du(repas).orElse(0));
        Map<UUID, Integer> effectifs = prevues.effectifs(repas.date());
        for (VariationPresences variation : presences) {
            valeur = variation.appliquer(valeur, effectifs);
        }
        return Math.max(0, valeur.setScale(0, RoundingMode.HALF_UP).intValueExact());
    }

    /** Facteur du prix de la denrée (1 s'il ne varie pas). */
    public BigDecimal facteurPrix(UUID denree) {
        return prix.getOrDefault(denree, BigDecimal.ONE);
    }

    /** Part de chaque choix d'un repas sur des parts de base égales (ADR 0121, 0151). */
    public Map<RecetteId, BigDecimal> partsDe(List<RecetteId> mets) {
        return partsDe(mets, RepartitionObservee.egales(mets));
    }

    /**
     * Part de chaque choix d'un repas (ADR 0151, 0170) : la part de base (popularité observée ou parts égales), sauf les parts fixées ;
     * les autres choix se partagent le reste au prorata de leur part de base. Des parts fixées qui dépassent le tout, ou qui couvrent
     * tous les choix, sont ramenées à leur proportion.
     */
    public Map<RecetteId, BigDecimal> partsDe(List<RecetteId> mets, Map<RecetteId, BigDecimal> base) {
        Map<RecetteId, BigDecimal> resultat = new HashMap<>();
        if (mets.size() == 1) {
            resultat.put(mets.getFirst(), BigDecimal.ONE);
            return resultat;
        }
        List<RecetteId> libres = mets.stream().filter(recette -> !parts.containsKey(recette)).toList();
        BigDecimal fixees = mets.stream().filter(parts::containsKey).map(parts::get).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (!libres.isEmpty() && fixees.compareTo(BigDecimal.ONE) < 0) {
            BigDecimal reste = BigDecimal.ONE.subtract(fixees);
            BigDecimal baseLibres = libres.stream().map(recette -> base.getOrDefault(recette, BigDecimal.ZERO))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            mets.forEach(recette -> resultat.put(recette, parts.containsKey(recette) ? parts.get(recette)
                    : prorata(reste, base.getOrDefault(recette, BigDecimal.ZERO), baseLibres, libres.size())));
            return resultat;
        }
        if (fixees.signum() == 0) {
            mets.forEach(recette -> resultat.put(recette, base.getOrDefault(recette, BigDecimal.ZERO)));
            return resultat;
        }
        mets.forEach(recette -> resultat.put(recette, parts.getOrDefault(recette, BigDecimal.ZERO).divide(fixees, MathContext.DECIMAL128)));
        return resultat;
    }

    /**
     * La part d'un choix libre dans le reste : au prorata de sa part de base ; également si les bases libres sont nulles ou égales
     * (même résultat, sans l'arrondi d'un produit puis d'un quotient).
     */
    private static BigDecimal prorata(BigDecimal reste, BigDecimal base, BigDecimal baseLibres, int libres) {
        BigDecimal egale = reste.divide(BigDecimal.valueOf(libres), MathContext.DECIMAL128);
        if (baseLibres.signum() == 0 || base.multiply(BigDecimal.valueOf(libres)).compareTo(baseLibres) == 0) {
            return egale;
        }
        return reste.multiply(base).divide(baseLibres, MathContext.DECIMAL128);
    }
}
