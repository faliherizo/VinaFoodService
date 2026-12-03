package ca.vinaitsolution.vinafoodservice.retention.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.retention.application.commande.PurgerCommande;
import ca.vinaitsolution.vinafoodservice.retention.application.port.Archivage;
import ca.vinaitsolution.vinafoodservice.retention.application.port.Destruction;
import ca.vinaitsolution.vinafoodservice.retention.domaine.entite.DureesRetention;
import ca.vinaitsolution.vinafoodservice.retention.domaine.entite.Purge;
import ca.vinaitsolution.vinafoodservice.retention.domaine.port.DureesRetentionRepository;
import ca.vinaitsolution.vinafoodservice.retention.domaine.port.RegistrePurgesRepository;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.CategorieRetention;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.OperationConservation;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.OrigineOperation;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.PurgeId;

import java.time.Instant;
import java.util.Arrays;

/**
 * Tâche planifiée de conservation (MT-08 b, règles 2 et 3 ; MT-08 c, règles 2 et 3 ; ADR 0031) : par catégorie dont le tenant a fixé la
 * durée, un lot de données échues est archivé (famille protégée ou durée d'archivage fixée) ou détruit ; les archives administratives et
 * d'audit échues sont détruites. Les archives cliniques et de surveillance ne le sont que par une disposition approuvée. Toute opération
 * non vide est consignée. Un gros arriéré se résorbe sur plusieurs passages.
 */
public class PurgerGestionnaire {

    public static final int LOT = 1000;

    private final DureesRetentionRepository politiques;
    private final Operations operations;
    private final RegistrePurgesRepository registre;
    private final Services services;

    /** Ce qui retire les données : destruction directe (ADR 0015), archivage et disposition (ADR 0031). */
    public record Operations(Destruction destruction, Archivage archivage) {
    }

    /** Horloge et identifiants. */
    public record Services(Horloge horloge, GenerateurIdentifiant generateur) {
    }

    public PurgerGestionnaire(DureesRetentionRepository politiques, Operations operations, RegistrePurgesRepository registre,
                              Services services) {
        this.politiques = politiques;
        this.operations = operations;
        this.registre = registre;
        this.services = services;
    }

    public int traiter(PurgerCommande commande) {
        DureesRetention politique = politiques.charger(commande.locataire());
        Instant maintenant = services.horloge().maintenant();
        return Arrays.stream(CategorieRetention.values()).mapToInt(categorie -> echues(politique, categorie, maintenant)
                + archivesEchues(politique, categorie, maintenant)).sum();
    }

    /** Catégorie et date limite d'une opération. */
    private record Lot(CategorieRetention categorie, Instant avant) {
    }

    private int echues(DureesRetention politique, CategorieRetention categorie, Instant maintenant) {
        return politique.limite(categorie, maintenant).map(avant -> new Lot(categorie, avant)).map(lot -> politique.archive(categorie)
                ? consigner(politique, lot, OperationConservation.ARCHIVAGE,
                        operations.archivage().archiver(politique.locataire(), categorie.name(), lot.avant(), LOT))
                : consigner(politique, lot, OperationConservation.DESTRUCTION,
                        operations.destruction().detruire(politique.locataire(), categorie.name(), lot.avant(), LOT))).orElse(0);
    }

    private int archivesEchues(DureesRetention politique, CategorieRetention categorie, Instant maintenant) {
        if (categorie.famille().estProtegee()) {
            return 0;
        }
        return politique.limiteArchive(categorie, maintenant).map(avant -> consigner(politique, new Lot(categorie, avant),
                OperationConservation.DESTRUCTION, operations.archivage().disposer(politique.locataire(), categorie.name(), avant, LOT)))
                .orElse(0);
    }

    private int consigner(DureesRetention politique, Lot lot, OperationConservation operation, int volume) {
        if (volume > 0) {
            registre.consigner(new Purge(new PurgeId(services.generateur().nouveau()), politique.locataire(), lot.categorie(), lot.avant(),
                    volume, services.horloge().maintenant(), OrigineOperation.tache(operation)));
        }
        return volume;
    }
}
