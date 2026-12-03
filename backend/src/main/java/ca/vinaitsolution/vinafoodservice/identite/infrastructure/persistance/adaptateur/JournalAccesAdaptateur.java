package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.application.port.JournalAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.EvenementAcces;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MethodeAuthentification;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.JournalAccesJpa;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Journal des accès en ajout seul (ADR 0045) : chaque entrée dans sa propre transaction, pour qu'un refus — dont la transaction de
 * la demande n'aboutit pas — reste inscrit. Le rôle applicatif n'a que {@code SELECT, INSERT} sur la table.
 */
@Repository
public class JournalAccesAdaptateur implements JournalAcces {

    private final EntityManager entites;
    private final PorteeLocataire portee;
    private final GenerateurIdentifiant identifiants;
    private final Horloge horloge;

    public JournalAccesAdaptateur(EntityManager entites, PorteeLocataire portee, GenerateurIdentifiant identifiants, Horloge horloge) {
        this.entites = entites;
        this.portee = portee;
        this.identifiants = identifiants;
        this.horloge = horloge;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void consigner(EvenementAcces evenement) {
        portee.appliquer(evenement.locataire());
        entites.persist(new JournalAccesJpa(new JournalAccesJpa.Valeurs(identifiants.nouveau(), evenement.locataire().valeur(),
                horloge.maintenant(), evenement.nature().name(), evenement.sujet().map(SujetUtilisateur::valeur).orElse(null),
                evenement.methode().map(MethodeAuthentification::code).orElse(null),
                evenement.origine().map(AdresseReseau::texte).orElse(null), evenement.detail().isEmpty() ? null : evenement.detail())));
    }
}
