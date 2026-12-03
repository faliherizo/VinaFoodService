package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.identite.application.commande.SessionLocaleCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinafoodservice.identite.application.port.UniteDeTravail;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteAnnuaire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteLocal;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteAnnuaireRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteLocalRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;

import java.util.Optional;

/**
 * Déconnexion côté serveur (ASVS V7.4.1) : la génération du compte de la méthode de la session (local ou annuaire) avance, ce qui
 * refuse dès la requête suivante tout jeton émis avant, sur tous les appareils de la personne. Journalisée. Sans compte de la
 * plateforme (session d'un fournisseur d'identité), rien à fermer ici.
 */
public class FermerSessionsLocalesGestionnaire {

    private final UtilisateurRepository utilisateurs;
    private final Comptes comptes;
    private final JournalAcces journal;
    private final UniteDeTravail unite;

    /** Comptes locaux et comptes d'annuaire du tenant. */
    public record Comptes(CompteLocalRepository locaux, CompteAnnuaireRepository annuaire) {
    }

    public FermerSessionsLocalesGestionnaire(UtilisateurRepository utilisateurs, Comptes comptes, JournalAcces journal,
                                             UniteDeTravail unite) {
        this.utilisateurs = utilisateurs;
        this.comptes = comptes;
        this.journal = journal;
        this.unite = unite;
    }

    public void traiter(SessionLocaleCommande commande) {
        boolean estFermee = unite.executer(() -> utilisateurs.parSujet(commande.locataire(), commande.sujet())
                .map(utilisateur -> revoquer(utilisateur, commande.methode())).orElse(false));
        if (estFermee) {
            journal.consigner(new EvenementAcces(commande.locataire(), EvenementAcces.Nature.DECONNEXION, Optional.of(commande.sujet()),
                    Optional.of(commande.methode()), Optional.empty(), ""));
        }
    }

    private boolean revoquer(Utilisateur utilisateur, MethodeAuthentification methode) {
        if (methode == MethodeAuthentification.ANNUAIRE) {
            Optional<CompteAnnuaire> compte = comptes.annuaire().chargerPourModification(utilisateur.locataire(), utilisateur.id());
            compte.ifPresent(trouve -> {
                trouve.revoquerSessions();
                comptes.annuaire().enregistrer(trouve);
            });
            return compte.isPresent();
        }
        Optional<CompteLocal> compte = comptes.locaux().chargerPourModification(utilisateur.locataire(), utilisateur.id());
        compte.ifPresent(trouve -> {
            trouve.revoquerSessions();
            comptes.locaux().enregistrer(trouve);
        });
        return compte.isPresent();
    }
}
