package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.CommencerReceptionCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionCommenceeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.ReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.BonLivraison;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.ReceptionId;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Commence la réception d'une commande envoyée d'un site de la portée de {@code approvisionnement.recevoir} (VF-10, EF-39, EF-41) :
 * numéro du bon de livraison et jour de la livraison (au plus aujourd'hui). Une commande dont la dernière réception est attestée en
 * gardant le reliquat attendu reçoit la livraison suivante par une réception de rang suivant (VF-91) ; sinon, elle n'en a qu'une.
 */
public class CommencerReceptionGestionnaire {

    public static final String LIVRAISON_INVALIDE = "approvisionnement.reception.livraison-invalide";

    private final AccesCommandes acces;
    private final ReceptionRepository receptions;
    private final Services services;

    /** Horloge et identifiants. */
    public record Services(Horloge horloge, GenerateurIdentifiant identifiants) {
    }

    public CommencerReceptionGestionnaire(AccesCommandes acces, ReceptionRepository receptions, Services services) {
        this.acces = acces;
        this.receptions = receptions;
        this.services = services;
    }

    public ReceptionCommenceeVue traiter(CommencerReceptionCommande commande) {
        CommandeFournisseur trouvee = acces.exiger(commande.locataire(), commande.commande(), PermissionApprovisionnement.RECEVOIR);
        Reception.Bon bon = bon(commande.bon());
        ReceptionId id = new ReceptionId(services.identifiants().nouveau());
        Acte par = new Acte(commande.auteur(), services.horloge().maintenant());
        Reception reception = receptions.charger(commande.locataire(), commande.commande())
                .map(precedente -> Reception.commencerSuivante(id, precedente, bon, par))
                .orElseGet(() -> Reception.commencer(id, trouvee, bon, par));
        receptions.ajouter(reception);
        return new ReceptionCommenceeVue(reception.id().valeur(), reception.revision().version().numero());
    }

    private Reception.Bon bon(CommencerReceptionCommande.Bon saisi) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<BonLivraison> numero = erreurs.champ(() -> new BonLivraison(saisi.numero().orElse(null)));
        Optional<LocalDate> livreLe = saisi.livreLe().filter(jour -> !jour.isAfter(services.horloge().aujourdhui()));
        if (livreLe.isEmpty()) {
            erreurs.ajouter("livreeLe", LIVRAISON_INVALIDE);
        }
        erreurs.verifier();
        return new Reception.Bon(numero.orElseThrow(), livreLe.orElseThrow());
    }
}
