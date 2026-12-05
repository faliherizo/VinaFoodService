package ca.vinaitsolution.vinafoodservice.menu.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RegleId;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Création (règle absente) ou modification d'une règle de composition sur la version lue. Les paramètres saisis sont des données du
 * tenant ; seule la stratégie est du logiciel (ADR 0119).
 */
public record DefinirRegleCommande(LocataireId locataire, Optional<RegleId> regle, Saisie saisie, VersionAgregat versionLue,
                                   Acteur auteur) {

    /** Règle saisie ; la sévérité est un texte, validé. */
    public record Saisie(String strategie, Parametres parametres, String severite, boolean estActive) {
    }

    /** Paramètres saisis ; ceux que la stratégie n'admet pas sont ignorés. */
    public record Parametres(Set<UUID> familles, List<AccordSaisi> accords, Optional<Integer> seuil, Set<UUID> typesRepas,
                             Set<UUID> typesPlat) {

        public Parametres {
            familles = Set.copyOf(familles);
            accords = List.copyOf(accords);
            typesRepas = Set.copyOf(typesRepas);
            typesPlat = Set.copyOf(typesPlat);
        }
    }

    /** Accord proscrit entre deux familles. */
    public record AccordSaisi(UUID premiere, UUID seconde) {
    }
}
