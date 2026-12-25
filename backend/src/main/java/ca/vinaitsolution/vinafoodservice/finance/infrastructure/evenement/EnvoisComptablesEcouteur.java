package ca.vinaitsolution.vinafoodservice.finance.infrastructure.evenement;

import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.BonDeCommandeEmis;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.finance.application.port.AchatsFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.CommandesFacturation;
import ca.vinaitsolution.vinafoodservice.finance.application.port.DeviseTenuePubliee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.DemandeChargeEmise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.evenement.DemandeCreditEmise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.EnvoisComptables;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.EcritureComptableVue;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.UUID;

/**
 * Boîte d'envoi comptable (VF-27, I7, I9 ; ADR 0161) : l'engagement d'une commande envoyée et chaque demande de crédit ou de charge émise
 * entrent dans la boîte d'envoi du connecteur financier AVANT la validation de la transaction qui les publie : le fait et son envoi
 * programmé sont validés ou annulés ensemble (aucune perte, aucun envoi fantôme). Rien n'est programmé sans connecteur actif qui assure
 * cet envoi ; un fait rejoué ne programme pas un second envoi. Aucun appel réseau ici : la tâche planifiée expédie. L'engagement est
 * dans la devise de tenue du tenant (prix convenus, ADR 0172, 0209) ; une demande, dans sa devise.
 */
@Component
public class EnvoisComptablesEcouteur {

    private final EnvoisComptables envois;
    private final Achats achats;
    private final Contexte contexte;

    /** Commandes envoyées (valeur, site) et leur fournisseur, lus dans l'approvisionnement par les ports de la finance. */
    public record Achats(AchatsFinance valeurs, CommandesFacturation commandes) {
    }

    /** Horloge (date de la pièce) et devise de tenue du tenant. */
    public record Contexte(Horloge horloge, DeviseTenuePubliee tenue) {
    }

    public EnvoisComptablesEcouteur(EnvoisComptables envois, Achats achats, Contexte contexte) {
        this.envois = envois;
        this.achats = achats;
        this.contexte = contexte;
    }

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT, fallbackExecution = true)
    public void engager(BonDeCommandeEmis evenement) {
        achats.valeurs().achat(evenement.locataire(), new CommandeId(evenement.commande()))
                .filter(achat -> achat.valeurCommandee().signum() > 0)
                .ifPresent(achat -> achats.commandes().commande(evenement.locataire(), achat.numero()).ifPresent(commande ->
                        envois.programmer(evenement.locataire(), new EcritureComptableVue(EcritureComptableVue.Nature.ENGAGEMENT,
                                new EcritureComptableVue.PieceComptable(evenement.commande(), achat.numero(),
                                        contexte.horloge().aujourdhui()),
                                new EcritureComptableVue.ImputationComptable(achat.site(), commande.fournisseurId()),
                                new EcritureComptableVue.SommeComptable(achat.valeurCommandee(),
                                        contexte.tenue().devise(evenement.locataire()))))));
    }

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT, fallbackExecution = true)
    public void demanderCredit(DemandeCreditEmise evenement) {
        envois.programmer(evenement.locataire(), demande(EcritureComptableVue.Nature.DEMANDE_CREDIT, new Demande(evenement.demande(),
                evenement.numero(), evenement.destinataire(), evenement.somme()), jour(evenement.emiseLe())));
    }

    @TransactionalEventListener(phase = TransactionPhase.BEFORE_COMMIT, fallbackExecution = true)
    public void demanderCharge(DemandeChargeEmise evenement) {
        envois.programmer(evenement.locataire(), demande(EcritureComptableVue.Nature.DEMANDE_CHARGE, new Demande(evenement.demande(),
                evenement.numero(), evenement.destinataire(), evenement.somme()), jour(evenement.emiseLe())));
    }

    /** Demande émise : identifiant, numéro, destinataire et somme. */
    record Demande(UUID id, String numero, DemandeCreditEmise.Destinataire destinataire, DemandeCreditEmise.Somme somme) {
    }

    static EcritureComptableVue demande(EcritureComptableVue.Nature nature, Demande demande, LocalDate jour) {
        BigDecimal montant = demande.somme().montant().abs();
        return new EcritureComptableVue(nature, new EcritureComptableVue.PieceComptable(demande.id(), demande.numero(), jour),
                new EcritureComptableVue.ImputationComptable(demande.destinataire().site(), demande.destinataire().fournisseur()),
                new EcritureComptableVue.SommeComptable(montant, demande.somme().devise()));
    }

    private static LocalDate jour(Instant instant) {
        return LocalDate.ofInstant(instant, ZoneOffset.UTC);
    }
}
