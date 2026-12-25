package ca.vinaitsolution.vinafoodservice.menu.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Parametre;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Création (règle absente) ou modification d'une règle de composition sur la version lue. Les paramètres saisis sont des données du
 * tenant ; seule la stratégie est du logiciel (ADR 0119).
 */
public record DefinirRegleCommande(LocataireId locataire, Optional<RegleId> regle, Saisie saisie, VersionAgregat versionLue,
                                   Acteur auteur) {

    /** Règle saisie ; la sévérité est un texte, validé ; la portée est un type de site du tenant (VF-90 ; absente : tous les sites). */
    public record Saisie(String strategie, Parametres parametres, String severite, boolean estActive, Optional<UUID> typeSiteId) {

        public Saisie {
            Objects.requireNonNull(typeSiteId, "typeSiteId");
        }

        /** Règle saisie pour tous les sites. */
        public Saisie(String strategie, Parametres parametres, String severite, boolean estActive) {
            this(strategie, parametres, severite, estActive, Optional.empty());
        }
    }

    /**
     * Paramètres saisis ; ceux que la stratégie n'admet pas sont ignorés. Une valeur absente ({@code null}) est gardée pour que la
     * validation la refuse sur son champ ({@code parametres.*}), jamais en erreur interne.
     */
    public record Parametres(Set<UUID> familles, List<AccordSaisi> accords, Optional<Integer> seuil, Set<UUID> typesRepas,
                             Set<UUID> typesPlat) {

        public Parametres {
            familles = Collections.unmodifiableSet(new HashSet<>(familles));
            accords = Collections.unmodifiableList(new ArrayList<>(accords));
            typesRepas = Collections.unmodifiableSet(new HashSet<>(typesRepas));
            typesPlat = Collections.unmodifiableSet(new HashSet<>(typesPlat));
        }

        /** Paramètres dont une valeur saisie est absente (accord absent ou à moitié saisi compris). */
        public Set<Parametre> incomplets() {
            Set<Parametre> incomplets = EnumSet.noneOf(Parametre.class);
            ajouterSiAbsente(incomplets, Parametre.FAMILLES, familles);
            ajouterSiAbsente(incomplets, Parametre.TYPES_REPAS, typesRepas);
            ajouterSiAbsente(incomplets, Parametre.TYPES_PLAT, typesPlat);
            if (accords.stream().anyMatch(accord -> accord == null || accord.premiere() == null || accord.seconde() == null)) {
                incomplets.add(Parametre.ACCORDS);
            }
            return Set.copyOf(incomplets);
        }

        private static void ajouterSiAbsente(Set<Parametre> incomplets, Parametre parametre, Set<UUID> valeurs) {
            if (valeurs.contains(null)) {
                incomplets.add(parametre);
            }
        }
    }

    /** Accord proscrit entre deux familles. */
    public record AccordSaisi(UUID premiere, UUID seconde) {
    }
}
