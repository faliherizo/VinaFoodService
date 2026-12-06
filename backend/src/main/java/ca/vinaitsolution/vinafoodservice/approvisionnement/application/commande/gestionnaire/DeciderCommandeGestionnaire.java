package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.DeciderCommandeCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.CanalFournisseurLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CanalVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.BonDeCommandeEmis;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;

/**
 * Valide et envoie une commande soumise, ou la retourne au chef avec un commentaire (VF-09, EF-37 ; ADR 0122) : décision d'une autre
 * personne que celle qui l'a soumise. La validation annonce {@link BonDeCommandeEmis} dans la même unité de travail : la boîte d'envoi
 * prépare l'avis au fournisseur avec l'enregistrement, ou rien n'est enregistré.
 */
public class DeciderCommandeGestionnaire {

    private final AccesCommandes acces;
    private final CanalFournisseurLecture canaux;
    private final Services services;

    /** Horloge, unité de travail et publication des événements. */
    public record Services(Horloge horloge, UniteDeTravail unite, PublicateurEvenements publicateur) {
    }

    public DeciderCommandeGestionnaire(AccesCommandes acces, CanalFournisseurLecture canaux, Services services) {
        this.acces = acces;
        this.canaux = canaux;
        this.services = services;
    }

    public VersionEnregistreeVue traiter(DeciderCommandeCommande commande) {
        CommandeFournisseur trouvee = acces.exiger(commande.locataire(), commande.commande(), PermissionApprovisionnement.VALIDER);
        Modification modification = new Modification(commande.versionLue(), commande.auteur(), services.horloge().maintenant());
        if (!commande.decision().estValidation()) {
            trouvee.retourner(new Commentaire(commande.decision().commentaire().orElse("")), modification);
            acces.commandes().enregistrer(trouvee, commande.versionLue());
            return new VersionEnregistreeVue(trouvee.revision().version().numero());
        }
        trouvee.valider(modification);
        return services.unite().executer(() -> {
            acces.commandes().enregistrer(trouvee, commande.versionLue());
            CanalVue canal = canaux.canal(commande.locataire(), trouvee.entete().fournisseur()).orElse(CanalVue.JAMAIS_REGLE);
            services.publicateur().publier(new BonDeCommandeEmis(commande.locataire(), trouvee.id().valeur(), canal.courriel()));
            return new VersionEnregistreeVue(trouvee.revision().version().numero());
        });
    }
}
