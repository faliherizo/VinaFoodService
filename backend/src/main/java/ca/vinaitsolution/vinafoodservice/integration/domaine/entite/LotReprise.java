package ca.vinaitsolution.vinafoodservice.integration.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ContenuLot;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EtatLot;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.LotRepriseId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.StatutLigneReprise;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Trace;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.VerdictLigne;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Lot de reprise des données (VF-29, EF-59 ; ADR 0136) : un fichier déposé, validé ligne par ligne sans rien écrire, puis appliqué
 * en une transaction autant de fois qu'on le rejoue. Son état se déduit de ses verdicts : rejeté s'il n'a aucune ligne reprise ou à
 * reprendre, sinon validé (avec ou sans erreurs) avant toute application, appliqué ensuite. Immuable : chaque application rend un
 * nouveau lot, à la version suivante (ADR 0040).
 */
public final class LotReprise {

    private final Identite identite;
    private final Depot depot;
    private final Suivi suivi;
    private final List<VerdictLigne> verdicts;

    /** Identifiant, tenant et numéro d'ordre du lot dans le tenant (« L-0012 »). */
    public record Identite(LotRepriseId id, LocataireId locataire, int numero) {

        public Identite {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(locataire, "locataire");
            if (numero < 1) {
                throw new IllegalArgumentException("Numéro de lot positif");
            }
        }
    }

    /** Fichier déposé (type, option d'activation, contenu) et son dépôt (qui, quand). */
    public record Depot(ContenuLot contenu, Trace trace) {

        public Depot {
            Objects.requireNonNull(contenu, "contenu");
            Objects.requireNonNull(trace, "trace");
        }
    }

    /** Dernière application (absente avant la première), nombre d'applications et version d'agrégat. */
    public record Suivi(Optional<Trace> application, int applications, VersionAgregat version) {

        public static final Suivi INITIAL = new Suivi(Optional.empty(), 0, VersionAgregat.INITIALE);

        public Suivi {
            Objects.requireNonNull(application, "application");
            Objects.requireNonNull(version, "version");
            if (application.isPresent() == (applications == 0)) {
                throw new IllegalArgumentException("Un lot appliqué porte sa dernière application");
            }
        }
    }

    private LotReprise(Identite identite, Depot depot, Suivi suivi, List<VerdictLigne> verdicts) {
        this.identite = Objects.requireNonNull(identite, "identite");
        this.depot = Objects.requireNonNull(depot, "depot");
        this.suivi = Objects.requireNonNull(suivi, "suivi");
        this.verdicts = List.copyOf(verdicts);
        if (this.verdicts.isEmpty()) {
            throw new IllegalArgumentException("Un lot porte au moins une ligne");
        }
        boolean applique = suivi.applications() > 0;
        if (this.verdicts.stream().anyMatch(verdict -> verdict.statut() == StatutLigneReprise.APPLIQUEE) && !applique
                || this.verdicts.stream().anyMatch(verdict -> verdict.statut() == StatutLigneReprise.A_APPLIQUER) && applique) {
            throw new IllegalArgumentException("Une ligne n'est appliquée qu'après une application, et rien ne reste à appliquer");
        }
    }

    /** Lot qui vient d'être validé : ses lignes sont à appliquer, déjà présentes ou rejetées ; rien n'est écrit. */
    public static LotReprise valide(Identite identite, Depot depot, List<VerdictLigne> verdicts) {
        return new LotReprise(identite, depot, Suivi.INITIAL, verdicts);
    }

    /** Lot relu de son dépôt. */
    public static LotReprise reconstituer(Identite identite, Depot depot, Suivi suivi, List<VerdictLigne> verdicts) {
        return new LotReprise(identite, depot, suivi, verdicts);
    }

    /**
     * Résultat d'une application (première ou rejouée) : les verdicts du module cible, une ligne par ligne du lot, remplacent les
     * précédents ; la version avance.
     */
    public LotReprise appliquer(List<VerdictLigne> resultats, Trace application) {
        List<Integer> attendus = verdicts.stream().map(VerdictLigne::numero).toList();
        if (!resultats.stream().map(VerdictLigne::numero).toList().equals(attendus)) {
            throw new IllegalArgumentException("Une application rend un verdict pour chaque ligne du lot, dans l'ordre");
        }
        return new LotReprise(identite, depot, new Suivi(Optional.of(application), Math.addExact(suivi.applications(), 1),
                suivi.version().suivante()), resultats);
    }

    public EtatLot etat() {
        boolean aucuneReprise = verdicts.stream().noneMatch(verdict -> verdict.statut() != StatutLigneReprise.REJETEE);
        if (aucuneReprise) {
            return EtatLot.REJETE;
        }
        if (suivi.applications() > 0) {
            return EtatLot.APPLIQUE;
        }
        return nombre(StatutLigneReprise.REJETEE) > 0 ? EtatLot.VALIDE_AVEC_ERREURS : EtatLot.VALIDE;
    }

    public int nombre(StatutLigneReprise statut) {
        return (int) verdicts.stream().filter(verdict -> verdict.statut() == statut).count();
    }

    public LotRepriseId id() {
        return identite.id();
    }

    public LocataireId locataire() {
        return identite.locataire();
    }

    public Identite identite() {
        return identite;
    }

    public ContenuLot contenu() {
        return depot.contenu();
    }

    public Trace depot() {
        return depot.trace();
    }

    public Suivi suivi() {
        return suivi;
    }

    public List<VerdictLigne> verdicts() {
        return verdicts;
    }
}
