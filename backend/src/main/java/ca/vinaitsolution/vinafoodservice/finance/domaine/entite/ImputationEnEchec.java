package ca.vinaitsolution.vinafoodservice.finance.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.ImputationNonRelancable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.politique.PolitiqueRepriseImputations;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatReprise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ImputationEnEchecId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Imputation budgétaire en échec, consignée pour être rejouée (VF-41 ; ADR 0160, 0169) : le fait à imputer, l'état de la reprise, le
 * nombre d'échecs, le prochain essai (tant qu'elle attend), le code du dernier échec — un nom d'exception, jamais un renseignement
 * personnel — et la date de la reprise réussie. Rejouer reste idempotent : l'imputation d'un fait n'inscrit rien deux fois.
 */
public final class ImputationEnEchec {

    public static final int CODE_MAX = 80;

    private final ImputationEnEchecId id;
    private final LocataireId locataire;
    private final FaitBudgetaire fait;
    private final Instant consigneeLe;
    private Suivi suivi;

    /** État, échecs, prochain essai, dernier code et reprise. */
    public record Suivi(EtatReprise etat, int essais, Optional<Instant> prochainEssai, String dernierCode, Optional<Instant> repriseLe) {

        public Suivi {
            Objects.requireNonNull(etat, "etat");
            Objects.requireNonNull(prochainEssai, "prochainEssai");
            Objects.requireNonNull(dernierCode, "dernierCode");
            Objects.requireNonNull(repriseLe, "repriseLe");
            if (essais < 0 || (etat == EtatReprise.EN_ATTENTE) != prochainEssai.isPresent()
                    || (etat == EtatReprise.REPRISE) != repriseLe.isPresent()) {
                throw new IllegalArgumentException("suivi incohérent");
            }
        }
    }

    /** Fait à imputer et instant de son premier échec. */
    public record Consignation(FaitBudgetaire fait, Instant le) {

        public Consignation {
            Objects.requireNonNull(fait, "fait");
            Objects.requireNonNull(le, "le");
        }
    }

    private ImputationEnEchec(ImputationEnEchecId id, LocataireId locataire, Consignation consignation, Suivi suivi) {
        this.id = Objects.requireNonNull(id, "id");
        this.locataire = Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(consignation, "consignation");
        this.fait = consignation.fait();
        this.consigneeLe = consignation.le();
        this.suivi = Objects.requireNonNull(suivi, "suivi");
    }

    /** Premier échec d'un fait : en attente, un essai dans une minute. */
    public static ImputationEnEchec consigner(ImputationEnEchecId id, LocataireId locataire, FaitBudgetaire fait, Echec echec) {
        return new ImputationEnEchec(id, locataire, new Consignation(fait, echec.le()), attente(1, echec));
    }

    public static ImputationEnEchec reconstituer(ImputationEnEchecId id, LocataireId locataire, Consignation consignation, Suivi suivi) {
        return new ImputationEnEchec(id, locataire, consignation, suivi);
    }

    /** Code de l'échec (nom d'exception, tronqué à {@value #CODE_MAX} caractères) et instant. */
    public record Echec(String code, Instant le) {

        public Echec {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(le, "le");
            code = code.length() > CODE_MAX ? code.substring(0, CODE_MAX) : code;
        }
    }

    /** Nouvel échec d'un essai : prochain essai selon la cadence, abandon au dernier. */
    public void echouer(Echec echec) {
        suivi = attente(suivi.essais() + 1, echec);
    }

    /** Essai réussi : les écritures sont inscrites. */
    public void reussir(Instant le) {
        suivi = new Suivi(EtatReprise.REPRISE, suivi.essais(), Optional.empty(), suivi.dernierCode(), Optional.of(le));
    }

    /** Relance d'une imputation abandonnée : en attente, essai immédiat, compte des échecs remis à zéro. */
    public void relancer(Instant le) {
        if (suivi.etat() != EtatReprise.ABANDONNEE) {
            throw new ImputationNonRelancable();
        }
        suivi = new Suivi(EtatReprise.EN_ATTENTE, 0, Optional.of(le), suivi.dernierCode(), Optional.empty());
    }

    private static Suivi attente(int essais, Echec echec) {
        Optional<Instant> prochain = PolitiqueRepriseImputations.prochainEssai(essais, echec.le());
        return new Suivi(prochain.isPresent() ? EtatReprise.EN_ATTENTE : EtatReprise.ABANDONNEE, essais, prochain, echec.code(),
                Optional.empty());
    }

    public ImputationEnEchecId id() {
        return id;
    }

    public LocataireId locataire() {
        return locataire;
    }

    public FaitBudgetaire fait() {
        return fait;
    }

    public Instant consigneeLe() {
        return consigneeLe;
    }

    public Suivi suivi() {
        return suivi;
    }
}
