package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirDeboursCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.UniteDeTravailFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.DeboursSaisiVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Ecriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.DeboursDepasseSolde;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.FactureIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.JournalRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EcritureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SaisieDebours;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SoldeFacture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Inscrit un débours constaté sur une facture (VF-22, EF-51 ; ADR 0160) : la facture doit être dans la portée de
 * {@code finance.budget.saisir} ; le débours ne dépasse jamais son solde à payer. Les débours d'une même facture sont sérialisés.
 */
public class SaisirDeboursGestionnaire {

    private final JournalRepository journal;
    private final Services services;

    /** Portée, horloge, identifiants et unité de travail. */
    public record Services(PorteeBudgets portee, Horloge horloge, GenerateurIdentifiant identifiants, UniteDeTravailFinance unite) {
    }

    public SaisirDeboursGestionnaire(JournalRepository journal, Services services) {
        this.journal = journal;
        this.services = services;
    }

    public DeboursSaisiVue traiter(SaisirDeboursCommande commande) {
        services.portee().sites(PermissionBudget.SAISIR);
        FactureId facture = new FactureId(commande.facture());
        SoldeFacture solde = journal.solde(commande.locataire(), facture)
                .filter(trouvee -> services.portee().couvre(PermissionBudget.SAISIR, trouvee.site()))
                .orElseThrow(FactureIntrouvable::new);
        SaisirDeboursCommande.Saisie brute = commande.saisie();
        SaisieDebours saisie = SaisieDebours.lire(new SaisieDebours.Brute(brute.date(), brute.montant(), brute.reference(),
                services.horloge().aujourdhui()));
        Instant maintenant = services.horloge().maintenant();
        UUID id = services.identifiants().nouveau();
        return services.unite().executer(() -> {
            journal.verrouillerFacture(commande.locataire(), facture);
            SoldeFacture courant = journal.solde(commande.locataire(), facture).orElseThrow(FactureIntrouvable::new);
            if (saisie.montant().compareTo(courant.solde()) > 0) {
                throw new DeboursDepasseSolde();
            }
            journal.inscrire(commande.locataire(), List.of(new Ecriture(new EcritureId(id), commande.locataire(),
                    new Ecriture.Imputation(solde.site(), saisie.date()),
                    new Ecriture.Mouvement(NatureEcriture.DEBOURS, saisie.montant(), solde.devise()),
                    new Ecriture.Origine(SourceEcriture.DEBOURS, id, saisie.reference().orElse(solde.numero()),
                            new Ecriture.Rattachement(Optional.empty(), Optional.of(facture))),
                    new Acte(commande.auteur(), maintenant))));
            return new DeboursSaisiVue(id);
        });
    }
}
