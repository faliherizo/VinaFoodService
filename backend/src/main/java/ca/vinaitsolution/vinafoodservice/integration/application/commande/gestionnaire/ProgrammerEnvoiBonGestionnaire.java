package ca.vinaitsolution.vinafoodservice.integration.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.integration.application.commande.ProgrammerEnvoiBonCommande;
import ca.vinaitsolution.vinafoodservice.integration.application.port.ContenusBons;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.BonAEnvoyerVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.EnvoiBon;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ConnecteurRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.EnvoiBonRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.Capacite;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiBonId;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.FournisseurId;

/**
 * Programme l'envoi d'un bon validé par l'API de son fournisseur (EF-37, ADR 0157), dans la transaction de la validation (boîte d'envoi
 * transactionnelle) : seulement si le fournisseur a un connecteur actif qui envoie les bons ; un bon (commande et avenant, VF-92) déjà
 * programmé ne l'est pas deux fois. Aucun appel réseau ici : l'envoi est servi par le passage planifié.
 */
public class ProgrammerEnvoiBonGestionnaire {

    private final ConnecteurRepository connecteurs;
    private final EnvoiBonRepository envois;
    private final ContenusBons contenus;
    private final Outils outils;

    /** Identifiants et horloge. */
    public record Outils(GenerateurIdentifiant generateur, Horloge horloge) {
    }

    public ProgrammerEnvoiBonGestionnaire(ConnecteurRepository connecteurs, EnvoiBonRepository envois, ContenusBons contenus,
                                          Outils outils) {
        this.connecteurs = connecteurs;
        this.envois = envois;
        this.contenus = contenus;
        this.outils = outils;
    }

    /** Vrai si un envoi a été programmé ; faux sans connecteur qui envoie les bons, ou si ce bon avait déjà le sien. */
    public boolean traiter(ProgrammerEnvoiBonCommande commande) {
        BonAEnvoyerVue bon = commande.bon();
        FournisseurId fournisseur = new FournisseurId(bon.fournisseur());
        if (connecteurs.charger(commande.locataire(), fournisseur).filter(connecteur -> connecteur.assure(Capacite.BONS)).isEmpty()) {
            return false;
        }
        return envois.programmer(EnvoiBon.programmer(new EnvoiBonId(outils.generateur().nouveau()), commande.locataire(),
                new EnvoiBon.Destination(fournisseur, bon.commande(), bon.numero(), contenus.rediger(bon), bon.avenant()),
                outils.horloge().maintenant()));
    }
}
