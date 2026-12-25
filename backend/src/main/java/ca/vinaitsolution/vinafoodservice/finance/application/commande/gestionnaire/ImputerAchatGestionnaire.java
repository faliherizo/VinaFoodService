package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.ImputerAchatCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.AchatsFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.service.DeviseTenue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.AchatFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Ecriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.JournalRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.service.RegularisationAchat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.CommandeId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EcritureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Impute un fait d'achat au journal (VF-22, EF-51 ; ADR 0160) : relit la commande (port publié de l'approvisionnement) et ses factures,
 * calcule l'engagement et le compte à payer cibles, et inscrit l'écart avec ce que le journal porte déjà, sous le verrou de la
 * commande, dans la devise de tenue (ADR 0172 : les prix convenus le sont déjà, les factures étrangères y sont converties). Rejouer un
 * fait n'inscrit rien ; une commande inconnue ou non envoyée n'inscrit rien ; une commande annulée après l'envoi libère son
 * engagement (VF-92).
 */
public class ImputerAchatGestionnaire {

    /** Auteur des écritures inscrites par les abonnés aux événements. */
    public static final Acteur IMPUTATION = new Acteur("finance.imputation");

    private final JournalRepository journal;
    private final AchatsFinance achats;
    private final Services services;

    /** Unité de travail, horloge, identifiants et devise de tenue du tenant. */
    public record Services(UniteDeTravailFinance unite, Horloge horloge, GenerateurIdentifiant identifiants, DeviseTenue tenue) {
    }

    public ImputerAchatGestionnaire(JournalRepository journal, AchatsFinance achats, Services services) {
        this.journal = journal;
        this.achats = achats;
        this.services = services;
    }

    public void traiter(ImputerAchatCommande commande) {
        LocataireId locataire = commande.locataire();
        CommandeId id = new CommandeId(commande.commande());
        services.unite().executer(() -> {
            journal.verrouillerAchat(locataire, id);
            achats.achat(locataire, id).ifPresent(achat -> imputer(commande, achat));
            return null;
        });
    }

    private void imputer(ImputerAchatCommande commande, AchatFinanceVue achat) {
        LocataireId locataire = commande.locataire();
        CommandeId id = new CommandeId(commande.commande());
        RegularisationAchat.FaitsAchat faits = new RegularisationAchat.FaitsAchat(achat.valeurCommandee(),
                achat.reception().map(AchatFinanceVue.ReceptionFinance::valeurRecue), journal.factureAchat(locataire, id),
                achat.estAnnulee());
        Map<NatureEcriture, BigDecimal> ecarts = RegularisationAchat.ecarts(faits, journal.inscritAchat(locataire, id));
        if (ecarts.isEmpty()) {
            return;
        }
        ImputerAchatCommande.Fait fait = commande.fait();
        LocalDate date = date(fait, achat);
        String reference = fait.piece().map(ImputerAchatCommande.Piece::numero).orElse(achat.numero());
        Optional<FactureId> facture = fait.source() == SourceEcriture.FACTURE ? Optional.of(new FactureId(fait.id())) : Optional.empty();
        Ecriture.Origine origine = new Ecriture.Origine(fait.source(), fait.id(), reference,
                new Ecriture.Rattachement(Optional.of(commande.commande()), facture));
        Acte inscrite = new Acte(IMPUTATION, services.horloge().maintenant());
        Devise devise = services.tenue().de(locataire);
        List<Ecriture> ecritures = ecarts.entrySet().stream().map(ecart -> new Ecriture(new EcritureId(services.identifiants().nouveau()),
                locataire, new Ecriture.Imputation(new SiteId(achat.site()), date),
                new Ecriture.Mouvement(ecart.getKey(), ecart.getValue(), devise), origine, inscrite)).toList();
        journal.inscrire(locataire, ecritures);
    }

    /** Date d'effet : la facture, le jour de livraison de la réception attestée, ou le jour de l'envoi de la commande. */
    private LocalDate date(ImputerAchatCommande.Fait fait, AchatFinanceVue achat) {
        return fait.piece().map(ImputerAchatCommande.Piece::date)
                .or(() -> achat.reception().filter(recue -> fait.source() == SourceEcriture.RECEPTION)
                        .map(AchatFinanceVue.ReceptionFinance::livreeLe))
                .orElseGet(() -> services.horloge().aujourdhui());
    }
}
