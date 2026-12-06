package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.ReglerCanalCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.FournisseursApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CanalFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.CanalHorsPortee;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.exception.FournisseurIntrouvable;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.port.CanalFournisseurRepository;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.AdresseCourriel;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;

import java.util.Optional;

/**
 * Règle le canal d'envoi des bons d'un fournisseur (VF-09, EF-37 ; ADR 0122) : l'adresse de l'avis, ou le portail seul. Le canal vaut
 * pour tous les sites : la permission doit valoir sur tout le tenant (403 sinon). Consigné au journal de configuration.
 */
public class ReglerCanalGestionnaire {

    private final CanalFournisseurRepository canaux;
    private final FournisseursApprovisionnement fournisseurs;
    private final Services services;

    /** Portée de l'utilisateur et horloge. */
    public record Services(PorteeUtilisateur portee, Horloge horloge) {
    }

    public ReglerCanalGestionnaire(CanalFournisseurRepository canaux, FournisseursApprovisionnement fournisseurs, Services services) {
        this.canaux = canaux;
        this.fournisseurs = fournisseurs;
        this.services = services;
    }

    @ModificationConfiguration(domaine = "approvisionnement.canal.regler", objet = "fournisseur")
    public VersionEnregistreeVue traiter(ReglerCanalCommande commande) {
        if (services.portee().installationsAutorisees(PermissionApprovisionnement.CONFIGURER.code()).isPresent()) {
            throw new CanalHorsPortee();
        }
        Optional<AdresseCourriel> courriel = commande.courriel().filter(adresse -> !adresse.isBlank()).map(AdresseCourriel::new);
        if (fournisseurs.fournisseur(commande.locataire(), commande.fournisseur()).isEmpty()) {
            throw new FournisseurIntrouvable();
        }
        CanalFournisseur canal = CanalFournisseur.regler(commande.locataire(), commande.fournisseur(), courriel,
                new Modification(commande.versionLue(), commande.auteur(), services.horloge().maintenant()));
        canaux.enregistrer(canal, commande.versionLue());
        return new VersionEnregistreeVue(canal.revision().version().numero());
    }
}
