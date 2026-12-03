package ca.vinaitsolution.vinafoodservice.identite.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.ReauthentifierCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire.ReauthentifierGestionnaire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.VerificationIdentite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.EnrolementRequis;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.ReauthentificationRefusee;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.Reauthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Vérification d'identité publiée (VM-13) : délègue à la ré-authentification de l'enrôlement (ADR 0045) sans la modifier. Une méthode
 * de session sans mot de passe, ou une demande hors des plages internes, rend {@code INDISPONIBLE}.
 */
@Component
public class VerificationIdentiteAdaptateur implements VerificationIdentite {

    private final ReauthentifierGestionnaire reauthentification;

    public VerificationIdentiteAdaptateur(ReauthentifierGestionnaire reauthentification) {
        this.reauthentification = reauthentification;
    }

    @Override
    public Resultat verifier(LocataireId locataire, Preuve presentee) {
        Optional<MethodeAuthentification> parMotDePasse = MethodeAuthentification.parCode(presentee.methode());
        if (parMotDePasse.isEmpty()) {
            return Resultat.INDISPONIBLE;
        }
        Reauthentification preuve = new Reauthentification(parMotDePasse.get(), new MotDePasse(presentee.motDePasse()),
                presentee.origine().flatMap(AdresseReseau::lire));
        try {
            reauthentification.traiter(new ReauthentifierCommande(locataire, new SujetUtilisateur(presentee.sujet()), preuve));
            return Resultat.CONFIRMEE;
        } catch (ReauthentificationRefusee refus) {
            return Resultat.REFUSEE;
        } catch (EnrolementRequis horsReseau) {
            return Resultat.INDISPONIBLE;
        }
    }
}
