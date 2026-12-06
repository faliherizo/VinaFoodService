package ca.vinaitsolution.vinafoodservice.integration.domaine.entite;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.politique.PolitiqueResilience;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiComptableId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.SuiviEnvoi;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.TypeEnvoiComptable;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

/**
 * Envoi d'un fait au système comptable (VF-27, ENF-04 ; ADR 0161) : boîte d'envoi alimentée dans la transaction du fait (commande
 * émise, demande émise), servie hors transaction. Un envoi par fait et par nature (idempotence, transmise au système comptable par la
 * clé d'idempotence) ; le contenu, figé à la programmation, ne porte que des identifiants internes : les codes comptables sont résolus
 * à chaque essai, si bien qu'une correspondance ajoutée après un échec sert à la relance.
 */
public record EnvoiComptable(EnvoiComptableId id, LocataireId locataire, Objet objet, SuiviEnvoi suivi) {

    /** Nature, fait d'origine, référence lisible (au plus {@value #REFERENCE_MAXIMUM} caractères) et contenu. */
    public record Objet(TypeEnvoiComptable type, UUID fait, String reference, Contenu contenu) {

        public static final int REFERENCE_MAXIMUM = 40;

        public Objet {
            Objects.requireNonNull(type, "type");
            Objects.requireNonNull(fait, "fait");
            Objects.requireNonNull(contenu, "contenu");
            if (reference == null || reference.isBlank() || reference.length() > REFERENCE_MAXIMUM) {
                throw new IllegalArgumentException("Référence d'envoi hors bornes");
            }
        }
    }

    /** Site imputé, fournisseur, date d'effet, montant positif au cent et devise ISO à trois lettres. */
    public record Contenu(UUID site, UUID fournisseur, LocalDate date, BigDecimal montant, String devise) {

        public Contenu {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(fournisseur, "fournisseur");
            Objects.requireNonNull(date, "date");
            Objects.requireNonNull(montant, "montant");
            if (montant.signum() <= 0 || montant.scale() > 2 || devise == null || !devise.matches("[A-Z]{3}")) {
                throw new IllegalArgumentException("Contenu d'envoi comptable invalide");
            }
        }
    }

    public EnvoiComptable {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(objet, "objet");
        Objects.requireNonNull(suivi, "suivi");
    }

    public static EnvoiComptable programmer(EnvoiComptableId id, LocataireId locataire, Objet objet, Instant le) {
        return new EnvoiComptable(id, locataire, objet, SuiviEnvoi.programme(le));
    }

    /** Clé d'idempotence transmise au système comptable : la nature et le fait, jamais l'identifiant de l'envoi. */
    public String cleIdempotence() {
        return objet.type().name() + "-" + objet.fait();
    }

    public boolean estDu(Instant maintenant) {
        return suivi.estDu(maintenant);
    }

    public EnvoiComptable reussir(Instant le) {
        return avec(suivi.reussi(le));
    }

    public EnvoiComptable echouer(String code, Instant le, PolitiqueResilience politique) {
        return avec(suivi.echoue(code, le, politique));
    }

    public EnvoiComptable differer(Instant jusqua) {
        return avec(suivi.differe(jusqua));
    }

    public EnvoiComptable relancer(Instant le) {
        return avec(suivi.relance(le));
    }

    private EnvoiComptable avec(SuiviEnvoi nouveau) {
        return new EnvoiComptable(id, locataire, objet, nouveau);
    }
}
