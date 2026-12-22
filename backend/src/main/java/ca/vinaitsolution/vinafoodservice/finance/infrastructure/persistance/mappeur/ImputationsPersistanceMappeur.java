package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ImputationEnEchecVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.ImputationEnEchec;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatReprise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FaitBudgetaire;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ImputationEnEchecId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;
import ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.jpa.ImputationEnEchecJpa;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Colonnes de la file de reprise (VF-41) ↔ imputation en échec. Un fait d'achat porte sa commande et, pour une facture, le numéro et
 * la date de la pièce ; des écritures directes portent référence, date d'effet, devise et lignes. Ordre des colonnes :
 * celui de la projection HQL de {@code ImputationsEnEchecAdaptateur}.
 */
public final class ImputationsPersistanceMappeur {

    static final String ACHAT = "ACHAT";
    static final String ECRITURES = "ECRITURES";

    private ImputationsPersistanceMappeur() {
    }

    /** Genre et colonnes facultatives d'un fait. */
    public record Colonnes(String genre, Optional<UUID> commande, Optional<String> reference, Optional<LocalDate> date,
                           Optional<String> devise) {
    }

    public static Colonnes colonnes(FaitBudgetaire fait) {
        return switch (fait) {
            case FaitBudgetaire.Achat achat -> new Colonnes(ACHAT, Optional.of(achat.commande()),
                    achat.piece().map(FaitBudgetaire.Piece::numero), achat.piece().map(FaitBudgetaire.Piece::date), Optional.empty());
            case FaitBudgetaire.Ecritures ecritures -> new Colonnes(ECRITURES, Optional.empty(),
                    Optional.of(ecritures.reference().libelle()), Optional.of(ecritures.reference().date()),
                    Optional.of(ecritures.reference().devise()));
        };
    }

    public static FaitBudgetaire.Ligne ligne(Object[] colonnes) {
        return new FaitBudgetaire.Ligne((UUID) colonnes[1], NatureEcriture.valueOf((String) colonnes[2]), (BigDecimal) colonnes[3]);
    }

    public static ImputationEnEchec imputation(LocataireId locataire, Object[] colonnes, List<FaitBudgetaire.Ligne> lignes) {
        return ImputationEnEchec.reconstituer(new ImputationEnEchecId((UUID) colonnes[0]), locataire,
                new ImputationEnEchec.Consignation(fait(colonnes, lignes), (Instant) colonnes[12]), new ImputationEnEchec.Suivi(EtatReprise.valueOf((String) colonnes[8]),
                        ((Number) colonnes[9]).intValue(), Optional.ofNullable((Instant) colonnes[10]), (String) colonnes[11],
                        Optional.ofNullable((Instant) colonnes[13])));
    }

    private static FaitBudgetaire fait(Object[] colonnes, List<FaitBudgetaire.Ligne> lignes) {
        SourceEcriture source = SourceEcriture.valueOf((String) colonnes[2]);
        UUID fait = (UUID) colonnes[3];
        Optional<String> reference = Optional.ofNullable((String) colonnes[5]);
        if (ACHAT.equals(colonnes[1])) {
            return new FaitBudgetaire.Achat((UUID) colonnes[4], source, fait,
                    reference.map(numero -> new FaitBudgetaire.Piece(numero, (LocalDate) colonnes[6])));
        }
        return new FaitBudgetaire.Ecritures(source, fait, new FaitBudgetaire.Reference(reference.orElseThrow(), (LocalDate) colonnes[6],
                colonnes[7].toString().strip()), lignes);
    }

    public static ImputationEnEchecVue vue(Object[] colonnes) {
        return new ImputationEnEchecVue((UUID) colonnes[0], new ImputationEnEchecVue.Fait((String) colonnes[1], (String) colonnes[2],
                (UUID) colonnes[3], Optional.ofNullable((String) colonnes[5])), new ImputationEnEchecVue.Suivi((String) colonnes[8],
                ((Number) colonnes[9]).intValue(), Optional.ofNullable((Instant) colonnes[10]), (String) colonnes[11],
                (Instant) colonnes[12], Optional.ofNullable((Instant) colonnes[13])));
    }

    /** Identifiant d'une imputation réservée. */
    public static UUID identifiant(ImputationEnEchecJpa imputation) {
        return imputation.id();
    }

    /** Colonnes d'une imputation réservée, dans l'ordre de la lecture, son prochain essai repoussé de la durée du bail. */
    public static Object[] colonnes(ImputationEnEchecJpa imputation, Instant repousse) {
        return new Object[] {imputation.id(), imputation.genre(), imputation.source(), imputation.faitId(), imputation.commandeId(),
            imputation.reference(), imputation.dateEffet(), imputation.devise(), imputation.etat(), imputation.essais(), repousse,
            imputation.dernierCode(), imputation.consigneeLe(), imputation.repriseLe()};
    }
}
