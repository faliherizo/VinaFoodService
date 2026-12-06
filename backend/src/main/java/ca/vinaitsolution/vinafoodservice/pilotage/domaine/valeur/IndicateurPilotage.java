package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Indicateurs des tableaux de bord (EF-60, ADR 0141) : stratégies fermées du logiciel, que le tenant retient et ordonne (composition
 * du tableau de bord du socle, mêmes noms). Chacun exige, sur chaque site qu'il compte, les permissions de lecture du module qui le
 * publie — le coût servi et les pertes exigent aussi la lecture des coûts, comme les rapports (ADR 0128).
 */
public enum IndicateurPilotage {
    COUTS_SERVIS(Set.of(Permissions.PILOTAGE, Permissions.COUT), HorizonIndicateur.PERIODE, UniteIndicateur.MONTANT),
    PRESENCES_PREVUES(Set.of("prevision.lire"), HorizonIndicateur.JOUR, UniteIndicateur.PERSONNES),
    PERTES(Set.of(Permissions.PILOTAGE, Permissions.COUT), HorizonIndicateur.PERIODE, UniteIndicateur.MONTANT),
    COMMANDES_A_VALIDER(Set.of(Permissions.APPROVISIONNEMENT), HorizonIndicateur.INSTANT, UniteIndicateur.NOMBRE),
    COMMANDES_ENVOYEES(Set.of(Permissions.APPROVISIONNEMENT), HorizonIndicateur.INSTANT, UniteIndicateur.NOMBRE),
    VALEUR_INVENTAIRE(Set.of(Permissions.INVENTAIRE), HorizonIndicateur.INSTANT, UniteIndicateur.MONTANT),
    DENREES_A_SURVEILLER(Set.of(Permissions.INVENTAIRE), HorizonIndicateur.INSTANT, UniteIndicateur.NOMBRE),
    CYCLES_EN_VALIDATION(Set.of("menu.lire"), HorizonIndicateur.INSTANT, UniteIndicateur.NOMBRE),
    /** Alertes actives (EF-47, VF-14) : chaque type n'y compte que sur les sites où sa source est lisible. */
    ALERTES(Set.of(Permissions.INVENTAIRE), HorizonIndicateur.INSTANT, UniteIndicateur.NOMBRE);

    private final Set<String> permissions;
    private final HorizonIndicateur horizon;
    private final UniteIndicateur unite;

    IndicateurPilotage(Set<String> permissions, HorizonIndicateur horizon, UniteIndicateur unite) {
        this.permissions = permissions;
        this.horizon = horizon;
        this.unite = unite;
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
