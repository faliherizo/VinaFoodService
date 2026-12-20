package ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.audit.application.commande.ConsignerConsultationCommande;
import ca.vinaitsolution.vinafoodservice.audit.domaine.entite.ConsultationSensible;
import ca.vinaitsolution.vinafoodservice.audit.domaine.port.ConsultationSensibleRepository;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.Consultation;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.ConsultationSensibleId;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PublicateurEvenements;
import ca.vinaitsolution.vinafoodservice.audit.domaine.evenement.ConsultationConsignee;

/** Consigne une consultation sensible, horodatée par l'horloge de la plateforme (jamais par le demandeur), puis l'annonce (ST-12 a). */
public class ConsignerConsultationGestionnaire {

    private final ConsultationSensibleRepository journal;
    private final GenerateurIdentifiant generateur;
    private final Horloge horloge;
    private final PublicateurEvenements publicateur;

    public ConsignerConsultationGestionnaire(ConsultationSensibleRepository journal, GenerateurIdentifiant generateur,
                                             Horloge horloge, PublicateurEvenements publicateur) {
        this.journal = journal;
        this.generateur = generateur;
        this.horloge = horloge;
        this.publicateur = publicateur;
    }

    public void traiter(ConsignerConsultationCommande commande) {
        ConsignerConsultationCommande.Objet objet = commande.objet();
        journal.ajouter(new ConsultationSensible(new ConsultationSensibleId(generateur.nouveau()), commande.locataire(),
                commande.acteur(), new Consultation(objet.nature(), objet.personne(), objet.element(), commande.motif(),
                        horloge.maintenant())));
        publicateur.publier(new ConsultationConsignee(commande.locataire(), commande.acteur().sujet(), objet.nature().name(), objet.personne()));
    }
}
