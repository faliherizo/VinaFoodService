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
                new ImputationEnEchec.Consignation(fait(new Fait((String) colonnes[1], (String) colonnes[2], (UUID) colonnes[3],
                        (UUID) colonnes[4]), new Piece((String) colonnes[5], (LocalDate) colonnes[6], (String) colonnes[7]), lignes),
                        (Instant) colonnes[12]), new ImputationEnEchec.Suivi(EtatReprise.valueOf((String) colonnes[8]),
                        ((Number) colonnes[9]).intValue(), Optional.ofNullable((Instant) colonnes[10]), (String) colonnes[11],
                        Optional.ofNullable((Instant) colonnes[13])));
    }

    /** Imputation réservée, son prochain essai repoussé de la durée du bail. */
    public static ImputationEnEchec imputation(LocataireId locataire, ImputationEnEchecJpa imputation, Instant repousse,
                                               List<FaitBudgetaire.Ligne> lignes) {
        return ImputationEnEchec.reconstituer(new ImputationEnEchecId(imputation.id()), locataire, new ImputationEnEchec.Consignation(
                fait(new Fait(imputation.genre(), imputation.source(), imputation.faitId(), imputation.commandeId()),
                        new Piece(imputation.reference(), imputation.dateEffet(), imputation.devise()), lignes), imputation.consigneeLe()),
                new ImputationEnEchec.Suivi(EtatReprise.valueOf(imputation.etat()), imputation.essais(), Optional.of(repousse),
                        imputation.dernierCode(), Optional.ofNullable(imputation.repriseLe())));
    }

    /** Genre, source, identifiant et commande d'un fait lu. */
    private record Fait(String genre, String source, UUID id, UUID commande) {
    }

    /** Référence, date d'effet et devise d'un fait lu, chacune facultative selon le genre. */
    private record Piece(String reference, LocalDate date, String devise) {
    }

    private static FaitBudgetaire fait(Fait lu, Piece piece, List<FaitBudgetaire.Ligne> lignes) {
        SourceEcriture source = SourceEcriture.valueOf(lu.source());
        Optional<String> reference = Optional.ofNullable(piece.reference());
        if (ACHAT.equals(lu.genre())) {
            return new FaitBudgetaire.Achat(lu.commande(), source, lu.id(),
                    reference.map(numero -> new FaitBudgetaire.Piece(numero, piece.date())));
        }
        return new FaitBudgetaire.Ecritures(source, lu.id(), new FaitBudgetaire.Reference(reference.orElseThrow(), piece.date(),
                piece.devise().strip()), lignes);
    }

    public static ImputationEnEchecVue vue(Object[] colonnes) {
        return new ImputationEnEchecVue((UUID) colonnes[0], new ImputationEnEchecVue.Fait((String) colonnes[1], (String) colonnes[2],
                (UUID) colonnes[3], Optional.ofNullable((String) colonnes[5])), new ImputationEnEchecVue.Suivi((String) colonnes[8],
                ((Number) colonnes[9]).intValue(), Optional.ofNullable((Instant) colonnes[10]), (String) colonnes[11],
                (Instant) colonnes[12], Optional.ofNullable((Instant) colonnes[13])));
    }
}
