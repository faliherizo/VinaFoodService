package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AppartenanceOrganisationLecture;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.AppartenanceOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AppartenanceOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Doublure des appartenances : une au plus par utilisateur, isolées par tenant comme sous la RLS. */
public final class AppartenanceOrganisationMemoire implements AppartenanceOrganisationRepository, AppartenanceOrganisationLecture {

    private final List<AppartenanceOrganisation> appartenances = new ArrayList<>();
    private final List<Utilisateur> utilisateurs = new ArrayList<>();

    /** Le sujet n'est connu que d'un utilisateur inscrit, comme la jointure sur {@code identite.utilisateur}. */
    public void connaitre(Utilisateur utilisateur) {
        utilisateurs.add(utilisateur);
    }

    @Override
    public void enregistrer(AppartenanceOrganisation appartenance) {
        retirer(appartenance.locataire(), appartenance.utilisateur());
        appartenances.add(appartenance);
    }

    @Override
    public void retirer(LocataireId locataire, UtilisateurId utilisateur) {
        appartenances.removeIf(existante -> existante.locataire().equals(locataire) && existante.utilisateur().equals(utilisateur));
    }

    @Override
    public Optional<OrganisationPartenaireId> organisationDe(LocataireId locataire, UtilisateurId utilisateur) {
        return appartenances.stream().filter(existante -> existante.locataire().equals(locataire)
                && existante.utilisateur().equals(utilisateur)).findFirst().map(AppartenanceOrganisation::organisation);
    }

    @Override
    public Optional<OrganisationPartenaireId> organisationDuSujet(LocataireId locataire, String sujet) {
        return utilisateurs.stream().filter(utilisateur -> utilisateur.locataire().equals(locataire)
                        && utilisateur.identite().sujet().valeur().equals(sujet))
                .findFirst().flatMap(utilisateur -> organisationDe(locataire, utilisateur.id()));
    }
}
