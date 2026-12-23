package ca.vinaitsolution.vinafoodservice.identite.infrastructure.interception.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ExportDonnees;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteLocataire;
import ca.vinaitsolution.vinafoodservice.commun.application.port.ContexteUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Exports consignés au journal des accès (ADR 0196) : après chaque réponse réussie d'une route {@link ExportDonnees}, une entrée
 * {@code EXPORT_DONNEES} nomme le sujet du jeton et le code de l'export — ni méthode d'authentification, ni adresse réseau, ni
 * paramètre de la demande. Une route qui échoue n'est pas consignée : rien n'a été remis.
 */
@Aspect
@Component
public class InterceptionExportsAdaptateur {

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
        journal.consigner(new EvenementAcces(locataire.locataireId(), EvenementAcces.Nature.EXPORT_DONNEES,
                Optional.of(new SujetUtilisateur(utilisateur.acteur().sujet())), Optional.empty(), Optional.empty(), export.value()));
    }
}
