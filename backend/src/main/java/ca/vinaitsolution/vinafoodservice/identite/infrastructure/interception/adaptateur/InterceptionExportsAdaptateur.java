package ca.vinaitsolution.vinafoodservice.identite.infrastructure.interception.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ExportDonnees;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Exports consignés au journal des accès (ADR 0196) : après chaque réponse réussie d'une route {@link ExportDonnees}, une entrée
 * {@code EXPORT_DONNEES} nomme le sujet du jeton et le code de l'export — ni méthode d'authentification, ni adresse réseau, ni
 * paramètre de la demande. Une route qui échoue n'est pas consignée : rien n'a été remis. Si l'écriture au journal échoue après un
 * export réussi, le fichier est remis quand même (pas de 500 pour un fichier déjà produit) : l'échec est journalisé avec le code de
 * l'export, le tenant et le type d'exception, jamais le sujet ; cet export échappe alors à la détection.
 */
@Aspect
@Component
public class InterceptionExportsAdaptateur {

    private static final Logger JOURNAL = LoggerFactory.getLogger(InterceptionExportsAdaptateur.class);

    private final ContexteLocataire locataire;
    private final ContexteUtilisateur utilisateur;
    private final JournalAcces journal;

    public InterceptionExportsAdaptateur(ContexteLocataire locataire, ContexteUtilisateur utilisateur, JournalAcces journal) {
        this.locataire = locataire;
        this.utilisateur = utilisateur;
        this.journal = journal;
    }

    @AfterReturning("@annotation(export)")
    public void consigner(ExportDonnees export) {
        try {
            journal.consigner(new EvenementAcces(locataire.locataireId(), EvenementAcces.Nature.EXPORT_DONNEES,
                    Optional.of(new SujetUtilisateur(utilisateur.acteur().sujet())), Optional.empty(), Optional.empty(), export.value()));
        } catch (RuntimeException echec) {
            JOURNAL.warn("Export {} remis sans consignation au journal des accès : tenant {} ({})", export.value(),
                    locataire.locataireId().valeur(), echec.getClass().getSimpleName());
        }
    }
}
