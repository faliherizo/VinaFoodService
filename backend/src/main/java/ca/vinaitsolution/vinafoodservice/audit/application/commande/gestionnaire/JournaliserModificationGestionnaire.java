package ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.audit.application.commande.JournaliserModificationCommande;
import ca.vinaitsolution.vinafoodservice.audit.application.port.CalculEmpreinte;
import ca.vinaitsolution.vinafoodservice.audit.domaine.entite.EntreeJournalConfiguration;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.JournalConfigurationRepository;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TeteChaine;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;

/**
 * Ajoute une modification au journal du tenant (MT-05, règles 1 à 3) : tête verrouillée, version suivante de l'objet, maillon
 * chaîné. Appelé dans la transaction de la commande journalisée (ADR 0013).
 */
public class JournaliserModificationGestionnaire {

    private final JournalConfigurationRepository journal;
    private final Horloge horloge;
    private final CalculEmpreinte calcul;

    public JournaliserModificationGestionnaire(JournalConfigurationRepository journal, Horloge horloge, CalculEmpreinte calcul) {
        this.journal = journal;
        this.horloge = horloge;
        this.calcul = calcul;
    }

    public long traiter(JournaliserModificationCommande commande) {
        Modification modification = commande.modification();
        TeteChaine tete = journal.verrouillerTete(commande.locataire());
        int version = journal.derniereVersion(commande.locataire(), modification.domaine().famille(), modification.objet()) + 1;
        EntreeJournalConfiguration entree = EntreeJournalConfiguration.suivante(commande.locataire(), tete,
                new EntreeJournalConfiguration.Contexte(horloge.maintenant(), modification, version), calcul::empreinte);
        journal.ajouter(entree);
        return entree.rang();
    }
}
