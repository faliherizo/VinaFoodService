package ca.vinaitsolution.vinafoodservice.finance.domaine.evenement;

import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CanalRepondant;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Le fournisseur a accepté ou refusé une demande de crédit ou de charge (EF-43 ; ADR 0174) : le canal dit si la réponse vient du
 * portail du fournisseur, auquel cas les destinataires désignés par le tenant en sont avisés. Ni montant ni motif : l'avis ne porte que
 * le type et le lien.
 */
public record ReponseFournisseurDonnee(LocataireId locataire, UUID demande, String numero, String canal, Instant le)
        implements EvenementDomaine {

    public ReponseFournisseurDonnee {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(demande, "demande");
        Objects.requireNonNull(numero, "numero");
        Objects.requireNonNull(canal, "canal");
        Objects.requireNonNull(le, "le");
    }

    public boolean estParLePortail() {
        return CanalRepondant.PORTAIL_FOURNISSEUR.name().equals(canal);
    }
}
