package ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.ApprouverDispositionCommande;
import ca.vinaitsolution.vinafoodservice.retention.application.port.Archivage;
import ca.vinaitsolution.vinafoodservice.retention.domaine.entite.Disposition;
import ca.vinaitsolution.vinafoodservice.retention.domaine.entite.Purge;
import ca.vinaitsolution.vinafoodservice.retention.domaine.exception.DispositionIntrouvable;
import ca.vinaitsolution.vinafoodservice.retention.domaine.exception.DispositionRefusee;
import ca.vinaitsolution.vinafoodservice.retention.domaine.port.DispositionRepository;
import ca.vinaitsolution.vinafoodservice.retention.domaine.port.DureesRetentionRepository;
import ca.vinaitsolution.vinafoodservice.retention.domaine.port.RegistrePurgesRepository;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.CategorieRetention;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.DispositionId;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.OperationConservation;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.OrigineOperation;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.PurgeId;

import java.time.Instant;

/**
 * Approuve puis exécute une disposition (MT-08 c, règle 4, CA-2) : par une autre personne que le demandeur, une seule fois ; détruit les
 * archives de la catégorie échues selon la durée d'archivage du tenant, par lots bornés, et consigne la disposition avec son approbateur.
 */
public class ApprouverDispositionGestionnaire {

    /** Lots au plus par approbation : au-delà, une nouvelle demande reprend l'arriéré. */
    static final int LOTS_MAXIMAUX = 20;

    private final DispositionRepository dispositions;
    private final DureesRetentionRepository politiques;
    private final Archivage archivage;
    private final Services services;

    /** Horloge, identifiants et registre des opérations. */
    public record Services(Horloge horloge, GenerateurIdentifiant generateur, RegistrePurgesRepository registre) {
    }

    public ApprouverDispositionGestionnaire(DispositionRepository dispositions, DureesRetentionRepository politiques, Archivage archivage,
                                            Services services) {
        this.dispositions = dispositions;
        this.politiques = politiques;
        this.archivage = archivage;
        this.services = services;
    }

    public int traiter(ApprouverDispositionCommande commande) {
        Disposition disposition = dispositions.charger(commande.locataire(), new DispositionId(commande.disposition()))
                .orElseThrow(DispositionIntrouvable::new);
        disposition.exigerApprobationPar(commande.approbateur());
        CategorieRetention categorie = disposition.demande().categorie();
        Instant maintenant = services.horloge().maintenant();
        Instant avant = politiques.charger(commande.locataire()).limiteArchive(categorie, maintenant)
                .orElseThrow(() -> new DispositionRefusee(DispositionRefusee.SANS_ARCHIVAGE));
        int volume = detruire(disposition, avant);
        disposition.approuver(new Disposition.Approbation(commande.approbateur(), maintenant, volume));
        dispositions.mettreAJour(disposition);
        if (volume > 0) {
            services.registre().consigner(new Purge(new PurgeId(services.generateur().nouveau()), commande.locataire(), categorie, avant,
                    volume, maintenant, new OrigineOperation(OperationConservation.DISPOSITION, commande.approbateur().sujet())));
        }
        return volume;
    }

    private int detruire(Disposition disposition, Instant avant) {
        int total = 0;
        for (int lot = 0; lot < LOTS_MAXIMAUX; lot++) {
            int detruites = archivage.disposer(disposition.demande().locataire(), disposition.demande().categorie().name(), avant,
                    PurgerGestionnaire.LOT);
            total += detruites;
            if (detruites < PurgerGestionnaire.LOT) {
                break;
            }
        }
        return total;
    }
}
