package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.ConsignerSortEnvoiCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CommandeRepository;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;

import java.util.Optional;

/**
 * Consigne le sort de l'envoi d'un bon par un canal (VF-92, EF-37 ; ADR 0206), signalé par le module qui l'envoie : un échec définitif
 * sur une commande envoyée, ou un accusé qui lève l'échec. Sans portée d'utilisateur (aucune personne n'agit) ; une commande inconnue
 * ou d'un autre tenant, un bon dépassé par un avenant, ou un sort qui ne change rien, n'est pas écrit.
 */
public class ConsignerSortEnvoiGestionnaire {

    /** Auteur des changements consignés pour les modules d'envoi. */
    public static final Acteur ENVOI = new Acteur("approvisionnement.envoi");

    private final CommandeRepository commandes;
    private final Horloge horloge;

    public ConsignerSortEnvoiGestionnaire(CommandeRepository commandes, Horloge horloge) {
        this.commandes = commandes;
        this.horloge = horloge;
    }

    /** Vrai si la commande a changé. */
    public boolean traiter(ConsignerSortEnvoiCommande commande) {
        Optional<CommandeFournisseur> trouvee = commandes.charger(commande.locataire(), commande.commande());
        if (trouvee.isEmpty() || trouvee.get().cycle().avenant() != commande.avenant()) {
            return false;
        }
        CommandeFournisseur suivie = trouvee.get();
        VersionAgregat lue = suivie.revision().version();
        Modification modification = new Modification(lue, ENVOI, horloge.maintenant());
        boolean change = commande.estReussi() ? suivie.accuser(commande.canal(), modification)
                : suivie.consignerEchec(commande.canal(), modification);
        if (change) {
            commandes.enregistrer(suivie, lue);
        }
        return change;
    }
}
