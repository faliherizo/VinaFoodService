package ca.vinaitsolution.vinafoodservice.traiteur.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.traiteur.application.commande.ServirDemandeCommande;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.EnvironnementTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.application.service.PorteeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.DemandeTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.evenement.DemandeTraiteurServie;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.exception.DemandeIntrouvable;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.DemandeTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur.PermissionTraiteur;

/**
 * Le chef déclare servie une demande acceptée d'un site de sa portée (ADR 0145) : la demande est écrite, puis
 * {@link DemandeTraiteurServie} est publié dans la même transaction — l'inventaire en sort la proposition ({@code SORTIE_TRAITEUR}).
 */
public class ServirDemandeGestionnaire {

    private final DemandeTraiteurRepository demandes;
    private final PorteeTraiteur portee;
    private final EnvironnementTraiteur environnement;

    public ServirDemandeGestionnaire(DemandeTraiteurRepository demandes, PorteeTraiteur portee, EnvironnementTraiteur environnement) {
        this.demandes = demandes;
        this.portee = portee;
        this.environnement = environnement;
    }

    public void traiter(ServirDemandeCommande commande) {
        DemandeTraiteur demande = demandes.charger(commande.locataire(), commande.demande())
                .filter(lue -> portee.autorise(PermissionTraiteur.EXAMINER, lue.identite().site()))
                .orElseThrow(DemandeIntrouvable::new);
        DemandeTraiteurServie servie = demande.servir(commande.chef(), environnement.horloge().maintenant());
        demandes.enregistrer(demande);
        environnement.publicateur().publier(servie);
    }
}
