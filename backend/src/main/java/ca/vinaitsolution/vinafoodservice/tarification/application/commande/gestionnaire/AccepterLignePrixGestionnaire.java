package ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.AccepterLignePrixCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.SerialisationChargements;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ListePrixRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;

import java.util.Optional;

/**
 * Accepte une ligne en quarantaine (VF-03, CA-7) : son prix s'ajoute ; l'examinateur et l'instant sont retenus. L'acceptation
 * ajoute un prix en vigueur du fournisseur : elle prend le verrou de ses chargements (VF-03c), sans quoi un chargement simultané
 * calculerait ses variations contre le prix que l'acceptation remplace.
 */
public class AccepterLignePrixGestionnaire extends ExamenLignePrixGestionnaire {

    private final SerialisationChargements serialisation;

    public AccepterLignePrixGestionnaire(ListePrixRepository listes, PorteeTarification portee, Horloge horloge,
                                         SerialisationChargements serialisation) {
        super(listes, portee, horloge);
        this.serialisation = serialisation;
    }

    public VersionEnregistreeVue traiter(AccepterLignePrixCommande commande) {
        LigneVisee ligne = new LigneVisee(commande.locataire(), commande.liste(), commande.numero());
        FournisseurId fournisseur = fournisseurDe(ligne);
        return serialisation.sousVerrou(commande.locataire(), fournisseur,
                () -> examiner(ligne, Optional.empty(), commande.versionLue(), commande.auteur()));
    }
}
