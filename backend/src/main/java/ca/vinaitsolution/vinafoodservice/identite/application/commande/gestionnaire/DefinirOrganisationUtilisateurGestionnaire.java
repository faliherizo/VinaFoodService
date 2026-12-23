package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.DefinirOrganisationUtilisateurCommande;
import ca.vinaitsolution.vinafoodservice.identite.application.port.OrganisationsPartenaires;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.AppartenanceOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.OrganisationPartenaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.UtilisateurIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AppartenanceOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.service.SuccessionAppartenances;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AppartenanceId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CibleAppartenance;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PeriodeAppartenance;

/**
 * Rattache un utilisateur du tenant au donneur d'ordre ou à une organisation partenaire, à partir du jour de l'horloge (VF-01c,
 * ADR 0101, 0201) : la période en cours se termine ce jour-là ; sa portée en découle dès la requête suivante. Le donneur d'ordre n'est
 * jamais un défaut : il se désigne comme une organisation.
 */
public class DefinirOrganisationUtilisateurGestionnaire {

    /** Services techniques : identifiant de la nouvelle période, jour du changement. */
    public record Services(GenerateurIdentifiant generateur, Horloge horloge) {
    }

    private final UtilisateurRepository utilisateurs;
    private final AppartenanceOrganisationRepository appartenances;
    private final OrganisationsPartenaires organisations;
    private final Services services;

    public DefinirOrganisationUtilisateurGestionnaire(UtilisateurRepository utilisateurs, AppartenanceOrganisationRepository appartenances,
                                                      OrganisationsPartenaires organisations, Services services) {
        this.utilisateurs = utilisateurs;
        this.appartenances = appartenances;
        this.organisations = organisations;
        this.services = services;
    }

    @ModificationConfiguration(domaine = "identite.appartenance.definir", objet = "utilisateur")
    public void traiter(DefinirOrganisationUtilisateurCommande commande) {
        utilisateurs.charger(commande.locataire(), commande.utilisateur()).orElseThrow(UtilisateurIntrouvable::new);
        if (commande.cible() instanceof CibleAppartenance.Partenaire(var organisation)
                && !organisations.existe(commande.locataire(), organisation)) {
            throw new OrganisationPartenaireIntrouvable();
        }
        AppartenanceOrganisation demandee = new AppartenanceOrganisation(new AppartenanceId(services.generateur().nouveau()),
                commande.locataire(), commande.utilisateur(), commande.cible(), PeriodeAppartenance.depuis(services.horloge().aujourdhui()));
        appartenances.appliquer(commande.locataire(), SuccessionAppartenances.rattacher(
                appartenances.enCours(commande.locataire(), commande.utilisateur()), demandee));
    }
}
