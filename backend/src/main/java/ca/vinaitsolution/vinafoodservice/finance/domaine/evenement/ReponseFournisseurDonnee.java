package ca.vinaitsolution.vinafoodservice.finance.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CanalRepondant;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Le fournisseur a accepté ou refusé une demande de crédit ou de charge (EF-43 ; ADR 0174) : le canal dit si la réponse vient du
 * portail du fournisseur, auquel cas les destinataires désignés par le tenant en sont avisés (l'avis ne porte que le type et le lien).
 * L'écart à contrepasser (EF-40, EF-51 ; ADR 0209) sert l'imputation budgétaire : nul pour une acceptation totale. Types neutres.
 */
public record ReponseFournisseurDonnee(LocataireId locataire, UUID demande, String numero, String canal, Instant le, Ecart ecart)
        implements EvenementDomaine {

    /**
     * Imputation faite à l'émission et part à en contrepasser : site livré, crédit ou charge, montant positif (zéro : rien), devise de
     * la demande et instant de l'émission (date d'effet de la contrepassation).
     */
    public record Ecart(UUID site, boolean estCredit, BigDecimal montant, String devise, Instant emiseLe) {

        public Ecart {
            Objects.requireNonNull(site, "site");
            Objects.requireNonNull(montant, "montant");
            Objects.requireNonNull(devise, "devise");
            Objects.requireNonNull(emiseLe, "emiseLe");
        }
    }

    public ReponseFournisseurDonnee {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(demande, "demande");
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(canal, "canal");
        Objects.requireNonNull(le, "le");
        Objects.requireNonNull(ecart, "ecart");
    }

    public boolean estParLePortail() {
        return CanalRepondant.PORTAIL_FOURNISSEUR.name().equals(canal);
    }
}
