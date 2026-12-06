package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.InscrireEcrituresCommande;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.Ecriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.JournalRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Devise;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EcritureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.List;

/**
 * Inscrit les écritures directes d'un fait de la finance (VF-22 ; ADR 0160) : charge interne d'un transfert reçu (au bénéficiaire, et
 * son crédit au site d'origine), demande de crédit ou de charge émise (ajustement). Uniques par fait, nature et site : rejouer le
 * fait n'inscrit rien. Un montant nul n'est pas inscrit.
 */
public class InscrireEcrituresGestionnaire {

    private final JournalRepository journal;
    private final Horloge horloge;
    private final GenerateurIdentifiant identifiants;

    public InscrireEcrituresGestionnaire(JournalRepository journal, Horloge horloge, GenerateurIdentifiant identifiants) {
        this.journal = journal;
        this.horloge = horloge;
        this.identifiants = identifiants;
    }

    public void traiter(InscrireEcrituresCommande commande) {
        InscrireEcrituresCommande.Fait fait = commande.fait();
        Acte inscrite = new Acte(ImputerAchatGestionnaire.IMPUTATION, horloge.maintenant());
        Ecriture.Origine origine = new Ecriture.Origine(fait.source(), fait.id(), fait.reference(), Ecriture.Rattachement.AUCUN);
        List<Ecriture> ecritures = commande.lignes().stream().filter(ligne -> ligne.montant().signum() != 0)
                .map(ligne -> new Ecriture(new EcritureId(identifiants.nouveau()), commande.locataire(),
                        new Ecriture.Imputation(new SiteId(ligne.site()), fait.date()),
                        new Ecriture.Mouvement(ligne.nature(), ligne.montant(), new Devise(fait.devise())), origine, inscrite))
                .toList();
        if (!ecritures.isEmpty()) {
            journal.inscrire(commande.locataire(), ecritures);
        }
    }
}
