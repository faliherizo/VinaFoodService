package ca.vinaitsolution.vinafoodservice.finance.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.finance.application.vue.CompteAPayerVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ConversionVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.EcritureVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SoldeFacture;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Tuples HQL du journal financier (ADR 0160, 0172) → solde d'une facture, écritures et comptes à payer. Colonnes dans l'ordre des
 * projections de {@code JournalRepositoryAdaptateur} et de {@code EcrituresLectureAdaptateur} ; une somme sans ligne vaut zéro.
 */
public final class JournalPersistanceMappeur {

    private JournalPersistanceMappeur() {
    }

    /** Somme lue, zéro si aucune ligne ne l'alimente. */
    public static BigDecimal ouZero(Object somme) {
        return somme == null ? BigDecimal.ZERO : (BigDecimal) somme;
    }

    /** Numéro, site, devise de tenue, montant des lignes et débours d'une facture. */
    public static SoldeFacture solde(Object[] colonnes) {
        return new SoldeFacture((String) colonnes[0], new SiteId((UUID) colonnes[1]), new Devise(((String) colonnes[2]).strip()),
                (BigDecimal) colonnes[3], ouZero(colonnes[4]));
    }

    /** Écriture et, à partir de la colonne 9, la conversion de la facture étrangère qui l'a fait naître. */
    public static EcritureVue ecriture(Object[] colonnes) {
        return new EcritureVue((UUID) colonnes[0], new EcritureVue.Lieu((UUID) colonnes[1], ""), (LocalDate) colonnes[2],
                new EcritureVue.Montant((String) colonnes[3], (BigDecimal) colonnes[4], ((String) colonnes[5]).strip()),
                new EcritureVue.Origine((String) colonnes[6], (String) colonnes[7]), (Instant) colonnes[8], conversion(colonnes, 9));
    }

    /** Compte à payer dans la devise de tenue et, à partir de la colonne 8, la conversion d'une facture étrangère. */
    public static CompteAPayerVue compte(Object[] colonnes) {
        String deviseTenue = ((String) colonnes[5]).strip();
        return new CompteAPayerVue((UUID) colonnes[0], new CompteAPayerVue.Piece((String) colonnes[1], (LocalDate) colonnes[2],
                (String) colonnes[3]), new EcritureVue.Lieu((UUID) colonnes[4], ""), (BigDecimal) colonnes[6], ouZero(colonnes[7]),
                deviseTenue, conversion(colonnes, 8).filter(trouvee -> !trouvee.devise().equals(deviseTenue)));
    }

    /** Conversion lue à partir de cette colonne (devise, montant d'origine, taux, date d'effet) ; absente sans devise d'origine. */
    private static Optional<ConversionVue> conversion(Object[] colonnes, int premiere) {
        return Optional.ofNullable((String) colonnes[premiere]).map(devise -> new ConversionVue(devise.strip(),
                (BigDecimal) colonnes[premiere + 1], TauxChangePersistanceMappeur.sansZerosInutiles((BigDecimal) colonnes[premiere + 2]),
                (LocalDate) colonnes[premiere + 3]));
    }
}
