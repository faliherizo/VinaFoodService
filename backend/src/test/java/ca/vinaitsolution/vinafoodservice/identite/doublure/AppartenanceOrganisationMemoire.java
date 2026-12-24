package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.ChangementAppartenance;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AppartenanceOrganisationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.AppartenanceVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.AppartenanceOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AppartenanceModifieeEntreTemps;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AppartenanceOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AppartenanceId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CibleAppartenance;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Doublure de l'historique des appartenances, isolé par tenant comme sous la RLS ; mêmes refus que la base : une seule période en
 * cours par utilisateur, aucune écriture sur une période qui n'est plus en cours.
 */
public final class AppartenanceOrganisationMemoire implements AppartenanceOrganisationRepository, AppartenanceOrganisationLecture {

    private final List<AppartenanceOrganisation> appartenances = new ArrayList<>();
    private final List<Utilisateur> utilisateurs = new ArrayList<>();

    /** Le sujet n'est connu que d'un utilisateur inscrit, comme la jointure sur {@code identite.utilisateur}. */
    public void connaitre(Utilisateur utilisateur) {
        utilisateurs.add(utilisateur);
    }

    @Override
    public Optional<AppartenanceOrganisation> enCours(LocataireId locataire, UtilisateurId utilisateur) {
        return de(locataire, utilisateur).filter(appartenance -> appartenance.periode().estEnCours()).findFirst();
    }

    @Override
    public void appliquer(LocataireId locataire, ChangementAppartenance changement) {
        switch (changement) {
            case ChangementAppartenance.Aucun aucun -> {
                // Rien à écrire.
            }
            case ChangementAppartenance.Ouverture(AppartenanceOrganisation ouverte) -> ouvrir(ouverte);
            case ChangementAppartenance.Correction(AppartenanceOrganisation corrigee) -> remplacerEnCours(locataire, corrigee);
            case ChangementAppartenance.Succession(AppartenanceOrganisation terminee, AppartenanceOrganisation ouverte) -> {
                remplacerEnCours(locataire, terminee);
                ouvrir(ouverte);
            }
            case ChangementAppartenance.Terminaison(AppartenanceOrganisation terminee) -> remplacerEnCours(locataire, terminee);
            case ChangementAppartenance.Retrait(AppartenanceOrganisation retiree) -> {
                AppartenanceOrganisation existante = enCoursDeMemeId(locataire, retiree.id());
                appartenances.remove(existante);
            }
        }
    }

    @Override
    @ReferentielBorne
    public List<AppartenanceVue> historique(LocataireId locataire, UtilisateurId utilisateur) {
        return de(locataire, utilisateur).sorted(Comparator.comparing((AppartenanceOrganisation appartenance) -> appartenance.periode().debut())
                        .reversed()).limit(ReferentielBorne.MAXIMUM)
                .map(appartenance -> new AppartenanceVue(appartenance.cible() instanceof CibleAppartenance.DonneurDOrdre,
                        appartenance.cible() instanceof CibleAppartenance.Partenaire(OrganisationPartenaireId organisation)
                                ? Optional.of(organisation.valeur()) : Optional.empty(),
                        appartenance.periode().debut(), appartenance.periode().fin())).toList();
    }

    @Override
    public Optional<CibleAppartenance> cibleDuSujet(LocataireId locataire, String sujet, LocalDate jour) {
        return utilisateurs.stream().filter(utilisateur -> utilisateur.locataire().equals(locataire)
                        && utilisateur.identite().sujet().valeur().equals(sujet)).findFirst()
                .flatMap(utilisateur -> de(locataire, utilisateur.id()).filter(appartenance -> appartenance.periode().couvre(jour))
                        .max(Comparator.comparing(appartenance -> appartenance.periode().debut())))
                .map(AppartenanceOrganisation::cible);
    }

    private java.util.stream.Stream<AppartenanceOrganisation> de(LocataireId locataire, UtilisateurId utilisateur) {
        return appartenances.stream().filter(appartenance -> appartenance.locataire().equals(locataire)
                && appartenance.utilisateur().equals(utilisateur));
    }

    private void ouvrir(AppartenanceOrganisation ouverte) {
        if (enCours(ouverte.locataire(), ouverte.utilisateur()).isPresent()) {
            throw new AppartenanceModifieeEntreTemps();
        }
        appartenances.add(ouverte);
    }

    private void remplacerEnCours(LocataireId locataire, AppartenanceOrganisation nouvelle) {
        appartenances.set(appartenances.indexOf(enCoursDeMemeId(locataire, nouvelle.id())), nouvelle);
    }

    private AppartenanceOrganisation enCoursDeMemeId(LocataireId locataire, AppartenanceId id) {
        return appartenances.stream().filter(appartenance -> appartenance.locataire().equals(locataire) && appartenance.id().equals(id)
                && appartenance.periode().estEnCours()).findFirst().orElseThrow(AppartenanceModifieeEntreTemps::new);
    }
}
