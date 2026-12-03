package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.identite.application.commande.ReinitialiserSecondFacteurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.SecondFacteurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.SecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;

import java.util.Optional;

/**
 * L'administrateur des accès retire le second facteur d'un utilisateur (appareil perdu, ADR 0045) : secret et codes de secours
 * supprimés ; la personne s'enrôlera de nouveau depuis le réseau de l'établissement. Journalisé avec l'auteur.
 */
public class ReinitialiserSecondFacteurGestionnaire {

    static final String PAR = "par ";

    private final UtilisateurRepository utilisateurs;
    private final SecondFacteurRepository facteurs;
    private final JournalAcces journal;

    public ReinitialiserSecondFacteurGestionnaire(UtilisateurRepository utilisateurs, SecondFacteurRepository facteurs,
                                                  JournalAcces journal) {
        this.utilisateurs = utilisateurs;
        this.facteurs = facteurs;
        this.journal = journal;
    }

    public void traiter(ReinitialiserSecondFacteurCommande commande) {
        Utilisateur utilisateur = utilisateurs.charger(commande.locataire(), commande.utilisateur())
                .orElseThrow(UtilisateurIntrouvable::new);
        if (!facteurs.supprimer(commande.locataire(), commande.utilisateur())) {
            throw new SecondFacteurIntrouvable();
        }
        journal.consigner(new EvenementAcces(commande.locataire(), EvenementAcces.Nature.SECOND_FACTEUR_REINITIALISE,
                Optional.of(utilisateur.identite().sujet()), Optional.empty(), Optional.empty(), PAR + commande.auteur().sujet()));
    }
}
