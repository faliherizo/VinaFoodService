package ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.PurgerJournalClesCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.port.ParametresSynchronisationLecture;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.politique.PolitiqueFenetreHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.port.OperationsSynchroniseesRepository;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.DureeHorsLigne;

/**
 * Purge le journal des clés d'un tenant au-delà de sa fenêtre hors ligne (VF-40, ADR 0168) : une clé reçue avant le seuil ne peut plus
 * reconnaître de doublon, puisque le rejeu de sa saisie serait refusé comme expiré. Chaque passage est borné à {@value #BORNE} clés
 * par tenant : un arriéré se résorbe sur les passages suivants sans tenir de longue transaction.
 */
public class PurgerJournalClesGestionnaire {

    /** Clés effacées au plus par passage et par tenant. */
    public static final int BORNE = 5_000;

    private final OperationsSynchroniseesRepository journal;
    private final ParametresSynchronisationLecture parametres;
    private final Horloge horloge;

    public PurgerJournalClesGestionnaire(OperationsSynchroniseesRepository journal, ParametresSynchronisationLecture parametres,
                                         Horloge horloge) {
        this.journal = journal;
        this.parametres = parametres;
        this.horloge = horloge;
    }

    /** @return le nombre de clés effacées */
    public int traiter(PurgerJournalClesCommande commande) {
        PolitiqueFenetreHorsLigne fenetre = new PolitiqueFenetreHorsLigne(parametres.duree(commande.locataire())
                .orElse(DureeHorsLigne.PAR_DEFAUT));
        return journal.purger(commande.locataire(), fenetre.seuilDePurge(horloge.maintenant()), BORNE);
    }
}
