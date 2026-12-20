package ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.commun.domaine.evenement.EvenementDomaine;
import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.ServirDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.ChiffrageService;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.EnvironnementTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.PorteeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.DemandeTraiteurServie;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.DemandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.DemandeTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.PermissionTraiteur;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Le chef déclare servie une demande acceptée d'un site de sa portée (ADR 0145) : la demande est écrite, puis
 * {@link DemandeTraiteurServie} est publié dans la même transaction — l'inventaire en sort la proposition ({@code SORTIE_TRAITEUR}) —,
 * avec l'avis au résident ({@code EtatDemandeTraiteurChange}, ADR 0171). Toujours dans cette transaction, le service est chiffré
 * sur les sorties écrites et son imputation publiée pour la finance, qui l'inscrit après validation (ADR 0176).
 */
public class ServirDemandeGestionnaire {

    private final DemandeTraiteurRepository demandes;
    private final PorteeTraiteur portee;
    private final EnvironnementTraiteur environnement;
    private final ChiffrageService chiffrage;

    public ServirDemandeGestionnaire(DemandeTraiteurRepository demandes, PorteeTraiteur portee, EnvironnementTraiteur environnement,
                                     ChiffrageService chiffrage) {
        this.demandes = demandes;
        this.portee = portee;
        this.environnement = environnement;
        this.chiffrage = chiffrage;
    }

    public void traiter(ServirDemandeCommande commande) {
        DemandeTraiteur demande = demandes.charger(commande.locataire(), commande.demande())
                .filter(lue -> portee.autorise(PermissionTraiteur.EXAMINER, lue.identite().site()))
                .orElseThrow(DemandeIntrouvable::new);
        Instant le = environnement.horloge().maintenant();
        DemandeTraiteurServie servie = demande.servir(commande.chef(), le);
        List<EvenementDomaine> evenements = new ArrayList<>(demande.changements());
        evenements.add(servie);
        PublicateurEvenements publicateur = environnement.publicateur();
        environnement.unite().executer(() -> {
            demandes.enregistrer(demande);
            evenements.forEach(publicateur::publier);
            chiffrage.chiffrer(demande, le).ifPresent(publicateur::publier);
        });
    }
}
