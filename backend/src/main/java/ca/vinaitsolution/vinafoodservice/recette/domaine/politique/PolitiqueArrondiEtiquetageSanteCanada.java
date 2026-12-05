package ca.vinaitsolution.vinafoodservice.recette.domaine.politique;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

/**
 * Arrondis du tableau de la valeur nutritive canadien (VF-05b, CA-6) : chaque nutriment a des paliers ; une valeur sous la borne
 * d'un palier (ou égale, si le palier l'inclut) s'arrondit au pas de ce palier, à la demie supérieure. Les seuils « 0 » de
 * l'étiquette et les arrondis du potassium, du calcium et du fer restent à valider avec la diététiste du client (ADR 0118, suivi).
 */
public final class PolitiqueArrondiEtiquetageSanteCanada implements PolitiqueArrondiEtiquetage {

    public static final String REFERENCE = "SANTE_CANADA";

    /** Palier : jusqu'à {@code borne} (incluse ou non), arrondi au {@code pas} ; sans borne, le dernier palier. */
    private record Palier(BigDecimal borne, boolean inclusive, BigDecimal pas) {

        static Palier sous(String borne, String pas) {
            return new Palier(new BigDecimal(borne), false, new BigDecimal(pas));
        }

        static Palier jusqua(String borne, String pas) {
            return new Palier(new BigDecimal(borne), true, new BigDecimal(pas));
        }

        static Palier ensuite(String pas) {
            return new Palier(null, true, new BigDecimal(pas));
        }

        boolean contient(BigDecimal valeur) {
            if (borne == null) {
                return true;
            }
            int comparaison = valeur.compareTo(borne);
            return comparaison < 0 || inclusive && comparaison == 0;
        }
    }

    private static final List<Palier> LIPIDES = List.of(Palier.sous("0.5", "0.1"), Palier.jusqua("5", "0.5"), Palier.ensuite("1"));
    private static final List<Palier> MINERAUX = List.of(Palier.sous("5", "1"), Palier.jusqua("140", "5"), Palier.ensuite("10"));
    private static final List<Palier> GLUCIDES = List.of(Palier.sous("0.5", "0.1"), Palier.ensuite("1"));

    private static final Map<String, List<Palier>> PALIERS = Map.ofEntries(
            Map.entry("ENERGIE", List.of(Palier.sous("5", "1"), Palier.jusqua("50", "5"), Palier.ensuite("10"))),
            Map.entry("LIPIDES", LIPIDES),
            Map.entry("LIPIDES_SATURES", LIPIDES),
            Map.entry("LIPIDES_TRANS", LIPIDES),
            Map.entry("CHOLESTEROL", List.of(Palier.ensuite("5"))),
            Map.entry("SODIUM", MINERAUX),
            Map.entry("POTASSIUM", MINERAUX),
            Map.entry("GLUCIDES", GLUCIDES),
            Map.entry("FIBRES", GLUCIDES),
            Map.entry("SUCRES", GLUCIDES),
            Map.entry("PROTEINES", GLUCIDES),
            Map.entry("CALCIUM", List.of(Palier.ensuite("10"))),
            Map.entry("FER", List.of(Palier.ensuite("0.1"))));

    @Override
    public String reference() {
        return REFERENCE;
    }

    @Override
    public BigDecimal arrondir(String nutriment, BigDecimal valeur) {
        return PALIERS.getOrDefault(nutriment, List.of()).stream().filter(palier -> palier.contient(valeur)).findFirst()
                .map(palier -> valeur.divide(palier.pas(), 0, RoundingMode.HALF_UP).multiply(palier.pas()))
                .orElse(valeur);
    }
}
