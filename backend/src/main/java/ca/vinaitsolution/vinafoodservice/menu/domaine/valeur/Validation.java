package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Validation d'un cycle (ADR 0120) : la dernière soumission (qui, quand) et la décision qui l'a suivie (qui, quand) ; pour un retour,
 * le commentaire général et les commentaires par cellule (VF-90) ; pour une approbation, les règles qui ont validé le cycle, figées
 * (VF-90, ADR 0205 ; absentes pour un cycle approuvé avant leur conservation). Vide tant que le cycle n'a jamais été soumis.
 */
public record Validation(Optional<Acte> soumission, Optional<Acte> decision, Optional<Commentaire> commentaire,
                         Map<RepasDuCycle, Commentaire> cellules, Optional<ReglesFigees> reglesFigees) {

    public static final Validation AUCUNE = new Validation(Optional.empty(), Optional.empty(), Optional.empty());

    public Validation {
        Objects.requireNonNull(soumission, "soumission");
        Objects.requireNonNull(decision, "decision");
        Objects.requireNonNull(commentaire, "commentaire");
        cellules = Map.copyOf(cellules);
        Objects.requireNonNull(reglesFigees, "reglesFigees");
    }

    /** Validation sans commentaire par cellule ni règle figée. */
    public Validation(Optional<Acte> soumission, Optional<Acte> decision, Optional<Commentaire> commentaire) {
        this(soumission, decision, commentaire, Map.of(), Optional.empty());
    }

    /** Nouvelle soumission : la décision, les commentaires et les règles figées précédents ne valent plus. */
    public static Validation soumise(Acteur par, Instant le) {
        return new Validation(Optional.of(new Acte(par, le)), Optional.empty(), Optional.empty());
    }

    /** Approbation, avec les règles qui ont validé le cycle (VF-90). */
    public Validation approuvee(Acte acte, ReglesFigees regles) {
        return new Validation(soumission, Optional.of(acte), Optional.empty(), Map.of(), Optional.of(regles));
    }

    /** Retour avec son commentaire général et ses commentaires par cellule (VF-90). */
    public Validation retournee(Acte acte, Retour retour) {
        return new Validation(soumission, Optional.of(acte), retour.general(), retour.cellules(), Optional.empty());
    }

    /** Vrai si cette personne a fait la dernière soumission. */
    public boolean estSoumisePar(Acteur acteur) {
        return soumission.map(Acte::par).filter(acteur::equals).isPresent();
    }
}
