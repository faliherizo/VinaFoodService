package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.AppartenanceVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.AppartenanceOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AppartenanceId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CibleAppartenance;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.PeriodeAppartenance;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.AppartenanceOrganisationJpa;

import java.util.Optional;
import java.util.UUID;

/** Appartenance du domaine ⇄ ligne de {@code identite.appartenance_organisation} (ADR 0201). */
public final class AppartenancePersistanceMappeur {

    private AppartenancePersistanceMappeur() {
    }

    public static AppartenanceOrganisationJpa ligne(AppartenanceOrganisation appartenance) {
        return new AppartenanceOrganisationJpa(new AppartenanceOrganisationJpa.Colonnes(appartenance.id().valeur(),
                appartenance.locataire().valeur(), appartenance.utilisateur().valeur(), estDonneurDOrdre(appartenance.cible()),
                partenaire(appartenance.cible()), appartenance.periode().debut(), appartenance.periode().fin().orElse(null)));
    }

    public static AppartenanceOrganisation appartenance(AppartenanceOrganisationJpa ligne) {
        AppartenanceOrganisationJpa.Colonnes colonnes = ligne.colonnes();
        return new AppartenanceOrganisation(new AppartenanceId(colonnes.id()), new LocataireId(colonnes.locataireId()),
                new UtilisateurId(colonnes.utilisateurId()), cible(ligne),
                new PeriodeAppartenance(colonnes.debut(), Optional.ofNullable(colonnes.fin())));
    }

    public static AppartenanceVue vue(AppartenanceOrganisationJpa ligne) {
        AppartenanceOrganisationJpa.Colonnes colonnes = ligne.colonnes();
        return new AppartenanceVue(colonnes.donneurOrdre(), Optional.ofNullable(colonnes.partenaireId()), colonnes.debut(),
                Optional.ofNullable(colonnes.fin()));
    }

    /** Le donneur d'ordre exige le drapeau positif ; une ligne sans drapeau désigne toujours un partenaire (contrainte de la table). */
    public static CibleAppartenance cible(AppartenanceOrganisationJpa ligne) {
        AppartenanceOrganisationJpa.Colonnes colonnes = ligne.colonnes();
        return colonnes.donneurOrdre() ? new CibleAppartenance.DonneurDOrdre()
                : new CibleAppartenance.Partenaire(new OrganisationPartenaireId(colonnes.partenaireId()));
    }

    public static boolean estDonneurDOrdre(CibleAppartenance cible) {
        return cible instanceof CibleAppartenance.DonneurDOrdre;
    }

    public static UUID partenaire(CibleAppartenance cible) {
        return cible instanceof CibleAppartenance.Partenaire(OrganisationPartenaireId organisation) ? organisation.valeur() : null;
    }
}
