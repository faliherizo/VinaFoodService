package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.EtablirAvenantCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.ServicesCycle;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.AvenantEtabliVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.evenement.AvenantEmis;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.AvenantRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.ReceptionRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.Avenant;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.AvenantId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DemandeAvenant;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifAvenant;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteCommandee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Établit un avenant au bon envoyé (VF-92, EF-37 ; ADR 0206) : une personne qui valide les commandes du site change des quantités, avec
 * un motif, avant toute réception. L'avenant est inscrit, puis la commande (le déclencheur des lignes vérifie qu'elles reprennent le
 * dernier avenant), et {@link AvenantEmis} est annoncé dans la même unité de travail : avis et envoi par API au fournisseur ;
 * engagement recalculé par la finance après la validation.
 */
public class EtablirAvenantGestionnaire {

    /** Lignes demandées au plus : celles d'une commande. */
    static final int LIGNES_MAX = CommandeFournisseur.LIGNES_MAX;

    private final AccesCommandes acces;
    private final Ecriture ecriture;
    private final ServicesCycle services;

    /** Réceptions (commencée ?) et avenants. */
    public record Ecriture(ReceptionRepository receptions, AvenantRepository avenants) {
    }

    public EtablirAvenantGestionnaire(AccesCommandes acces, Ecriture ecriture, ServicesCycle services) {
        this.acces = acces;
        this.ecriture = ecriture;
        this.services = services;
    }

    public AvenantEtabliVue traiter(EtablirAvenantCommande commande) {
        CommandeFournisseur trouvee = acces.exiger(commande.locataire(), commande.commande(), PermissionApprovisionnement.VALIDER);
        DemandeAvenant demande = new DemandeAvenant(new AvenantId(services.identifiants().nouveau()),
                new MotifAvenant(commande.demande().motif().orElse(null)), quantites(commande.demande()));
        boolean receptionCommencee = ecriture.receptions().charger(commande.locataire(), commande.commande()).isPresent();
        Avenant avenant = trouvee.amender(demande, new Modification(commande.versionLue(), commande.auteur(), services.horloge().maintenant()),
                receptionCommencee);
        return services.unite().executer(() -> {
            ecriture.avenants().ajouter(trouvee, avenant);
            acces.commandes().enregistrer(trouvee, commande.versionLue());
            services.diffusion().publicateur().publier(new AvenantEmis(commande.locataire(), trouvee.id().valeur(), avenant.id().valeur(),
                    avenant.numero(), services.courriel(commande.locataire(), trouvee)));
            return new AvenantEtabliVue(avenant.numero(), trouvee.revision().version().numero());
        });
    }

    /**
     * Nouvelles quantités par denrée.
     *
     * @throws ValidationEchouee sur {@code lignes} (trop nombreuses, denrée absente ou en double) ou sur {@code quantite}
     */
    private static Map<DenreeId, QuantiteCommandee> quantites(EtablirAvenantCommande.Demande demande) {
        if (demande.lignes().size() > LIGNES_MAX) {
            throw ValidationEchouee.surLeChamp(CommandeFournisseur.CHAMP_LIGNES, CommandeFournisseur.AVENANT_LIGNE_INCONNUE);
        }
        Map<DenreeId, QuantiteCommandee> quantites = new LinkedHashMap<>();
        for (EtablirAvenantCommande.Ligne ligne : demande.lignes()) {
            DenreeId denree = ligne.denree().map(DenreeId::new).orElseThrow(() -> ValidationEchouee.surLeChamp(
                    CommandeFournisseur.CHAMP_LIGNES, CommandeFournisseur.AVENANT_LIGNE_INCONNUE));
            if (quantites.put(denree, new QuantiteCommandee(ligne.quantite().orElse(null))) != null) {
                throw ValidationEchouee.surLeChamp(CommandeFournisseur.CHAMP_LIGNES, CommandeFournisseur.AVENANT_LIGNE_INCONNUE);
            }
        }
        return quantites;
    }
}
