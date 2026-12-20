package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Indicateurs des tableaux de bord (EF-60, ADR 0141) : stratégies fermées du logiciel, que le tenant retient et ordonne (composition
 * du tableau de bord du socle, mêmes noms). Chacun exige, sur chaque site qu'il compte, les permissions de lecture du module qui le
 * publie — le coût servi et les pertes exigent aussi la lecture des coûts, comme les rapports (ADR 0128). Un indicateur
 * « annoncé » (le budget, VF-52, ADR 0180) apparaît indisponible, sans valeur, à qui le tenant l'a composé sans lui en donner la
 * lecture ; les autres n'apparaissent pas (jamais un zéro).
 */
public enum IndicateurPilotage {
    COUTS_SERVIS(Set.of(Permissions.PILOTAGE, Permissions.COUT), HorizonIndicateur.PERIODE, UniteIndicateur.MONTANT, false),
    PRESENCES_PREVUES(Set.of("prevision.lire"), HorizonIndicateur.JOUR, UniteIndicateur.PERSONNES, false),
    PERTES(Set.of(Permissions.PILOTAGE, Permissions.COUT), HorizonIndicateur.PERIODE, UniteIndicateur.MONTANT, false),
    COMMANDES_A_VALIDER(Set.of(Permissions.APPROVISIONNEMENT), HorizonIndicateur.INSTANT, UniteIndicateur.NOMBRE, false),
    COMMANDES_ENVOYEES(Set.of(Permissions.APPROVISIONNEMENT), HorizonIndicateur.INSTANT, UniteIndicateur.NOMBRE, false),
    VALEUR_INVENTAIRE(Set.of(Permissions.INVENTAIRE), HorizonIndicateur.INSTANT, UniteIndicateur.MONTANT, false),
    DENREES_A_SURVEILLER(Set.of(Permissions.INVENTAIRE), HorizonIndicateur.INSTANT, UniteIndicateur.NOMBRE, false),
    CYCLES_EN_VALIDATION(Set.of("menu.lire"), HorizonIndicateur.INSTANT, UniteIndicateur.NOMBRE, false),
    /** Alertes actives (EF-47, VF-14) : chaque type n'y compte que sur les sites où sa source est lisible. */
    ALERTES(Set.of(Permissions.INVENTAIRE), HorizonIndicateur.INSTANT, UniteIndicateur.NOMBRE, false),
    /** Réalisé à date rapporté au budget au jour des sites comptés (VF-52 ; EF-51, EF-52), en pourcentage. */
    BUDGET(Set.of("finance.budget.lire"), HorizonIndicateur.INSTANT, UniteIndicateur.POURCENTAGE, true);

    private final Set<String> permissions;
    private final HorizonIndicateur horizon;
    private final UniteIndicateur unite;
    private final boolean estAnnonceSansLecture;

    IndicateurPilotage(Set<String> permissions, HorizonIndicateur horizon, UniteIndicateur unite, boolean estAnnonceSansLecture) {
        this.permissions = permissions;
        this.horizon = horizon;
        this.unite = unite;
        this.estAnnonceSansLecture = estAnnonceSansLecture;
    }

    /** Composé mais non lisible, l'indicateur s'annonce-t-il indisponible plutôt que de disparaître ? */
    public boolean estAnnonceSansLecture() {
        return estAnnonceSansLecture;
    }

    public Set<String> permissions() {
        return permissions;
    }

    public HorizonIndicateur horizon() {
        return horizon;
    }

    public UniteIndicateur unite() {
        return unite;
    }

    public static Optional<IndicateurPilotage> parNom(String nom) {
        return Arrays.stream(values()).filter(indicateur -> indicateur.name().equals(nom)).findFirst();
    }

    /** Les indicateurs connus de ces noms, dans leur ordre, sans doublon ; un nom retiré du logiciel est ignoré. */
    public static List<IndicateurPilotage> retenus(List<String> noms) {
        return noms.stream().map(IndicateurPilotage::parNom).flatMap(Optional::stream).distinct().toList();
    }

    /** Codes des permissions partagées par plusieurs indicateurs. */
    private static final class Permissions {
        static final String PILOTAGE = "pilotage.lire";
        static final String COUT = "cout.lire";
        static final String APPROVISIONNEMENT = "approvisionnement.lire";
        static final String INVENTAIRE = "inventaire.lire";
    }
}
