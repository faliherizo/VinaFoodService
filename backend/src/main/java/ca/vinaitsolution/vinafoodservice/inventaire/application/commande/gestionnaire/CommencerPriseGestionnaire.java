package ca.vinaitsolution.vinafoodservice.inventaire.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.inventaire.application.commande.CommencerPriseCommande;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ReferencesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.EnvironnementEcriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.PriseInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseDejaEnCours;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.SiteInventaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.PriseInventaireRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PeriodiciteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RoleReference;

/** Commence une prise d'inventaire (EF-32) sur les denrées qui ont une position au site ; une seule prise en cours par site. */
public class CommencerPriseGestionnaire {

    public static final String PERIODICITE_INCONNUE = "inventaire.periodicite.inconnue";

    private final ContexteInventaire contexte;
    private final ReferencesInventaire references;
    private final PriseInventaireRepository prises;
    private final EnvironnementEcriture environnement;

    public CommencerPriseGestionnaire(ContexteInventaire contexte, ReferencesInventaire references, PriseInventaireRepository prises,
                                      EnvironnementEcriture environnement) {
        this.contexte = contexte;
        this.references = references;
        this.prises = prises;
        this.environnement = environnement;
    }

    /**
     * @throws SiteInventaireIntrouvable si le site est hors de la portée de {@code inventaire.ecrire}, inconnu ou d'un autre tenant
     * @throws ValidationEchouee         sur {@code periodiciteId} : absente, ou pas une périodicité en vigueur du tenant
     * @throws PriseDejaEnCours          si le site a déjà une prise en cours
     */
    public PriseId traiter(CommencerPriseCommande commande) {
        contexte.exigerSite(commande.locataire(), commande.site(), PermissionInventaire.ECRIRE);
        PeriodiciteId periodicite = commande.periodicite().filter(id -> references.valeurs(commande.locataire(), RoleReference.PERIODICITES)
                        .stream().anyMatch(valeur -> valeur.id().equals(id.valeur()) && valeur.estEnVigueur()))
                .orElseThrow(() -> ValidationEchouee.surLeChamp("periodiciteId", PERIODICITE_INCONNUE));
        PriseId id = new PriseId(environnement.identifiants().nouveau());
        PriseInventaire.Entete entete = new PriseInventaire.Entete(commande.site(), periodicite, commande.auteur(),
                environnement.horloge().maintenant());
        return environnement.serialisation().sousVerrou(commande.locataire(), commande.site(), () -> {
            prises.ajouter(PriseInventaire.commencer(commande.locataire(), id, entete,
                    environnement.ecriture().positions(commande.locataire(), commande.site()).keySet()));
            return id;
        });
    }
}
