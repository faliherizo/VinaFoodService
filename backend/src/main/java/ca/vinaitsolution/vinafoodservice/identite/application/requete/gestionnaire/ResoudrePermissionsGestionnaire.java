package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AccesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AppartenanceOrganisationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.OrganisationsPartenaires;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ResoudrePermissionsRequete;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Permissions effectives (MT-07, règle 4) : rôles attribués à l'utilisateur actif, restreints aux sites que dessert
 * aujourd'hui son organisation partenaire s'il en a une, et privés alors de l'administration des accès (ADR 0101, 0107) ;
 * l'administrateur initial du tenant (MT-01) reçoit en plus l'administration des accès, et elle seule.
 */
public class ResoudrePermissionsGestionnaire {

    public static final String LIRE = "identite.lire";
    public static final String ADMINISTRER = "identite.administrer";
    /** Permissions de l'administration des accès : elles restent au donneur d'ordre (ADR 0107). */
    static final String PREFIXE_ACCES = "identite.";

    private final AccesLecture lecture;
    private final RegistreLocataires registre;
    private final AppartenanceOrganisationLecture appartenances;
    private final OrganisationsPartenaires organisations;

    public ResoudrePermissionsGestionnaire(AccesLecture lecture, RegistreLocataires registre,
                                           AppartenanceOrganisationLecture appartenances, OrganisationsPartenaires organisations) {
        this.lecture = lecture;
        this.registre = registre;
        this.appartenances = appartenances;
        this.organisations = organisations;
    }

    public Optional<PermissionsEffectivesVue> traiter(ResoudrePermissionsRequete requete) {
        Optional<PermissionsEffectivesVue> attribuees = lecture.permissionsDe(requete.locataire(), requete.sujet())
                .map(permissions -> dansLaPorteeDeLOrganisation(requete, permissions));
        if (!registre.estAdministrateurInitial(requete.locataire(), requete.sujet())) {
            return attribuees;
        }
        PermissionsEffectivesVue base = attribuees.orElseGet(PermissionsEffectivesVue::aucune);
        Set<String> toutLeTenant = new HashSet<>(base.toutLeTenant());
        toutLeTenant.addAll(Set.of(LIRE, ADMINISTRER));
        return Optional.of(new PermissionsEffectivesVue(toutLeTenant, base.parInstallation(), base.rattachement()));
    }

    /**
     * Résolue à chaque requête : une affectation qui se termine retire le site dès son jour de fin (CA-5). Sans organisation
     * partenaire, l'appartenance lue fait de l'utilisateur le donneur d'ordre (ADR 0195), jamais par défaut. Un utilisateur d'une
     * organisation partenaire n'administre jamais les accès : il pourrait sinon se détacher et retrouver tout le tenant (ADR 0107).
     */
    private PermissionsEffectivesVue dansLaPorteeDeLOrganisation(ResoudrePermissionsRequete requete, PermissionsEffectivesVue permissions) {
        return appartenances.organisationDuSujet(requete.locataire(), requete.sujet())
                .map(organisation -> rattachees(requete, organisation, permissions.sans(permission -> permission.startsWith(PREFIXE_ACCES))
                        .restreintesA(organisations.sitesDesservis(requete.locataire(), organisation))))
                .orElseGet(permissions::duDonneurDOrdre);
    }

    /**
     * Un utilisateur d'un fournisseur porte son fournisseur, qui ouvre ses seules données (ADR 0139) ; celui de toute autre organisation
     * — un prestataire, seule autre nature, ou une organisation inconnue, qui ne dessert alors aucun site — porte son prestataire, qui
     * limite ses lectures du budget à sa part (ADR 0195).
     */
    private PermissionsEffectivesVue rattachees(ResoudrePermissionsRequete requete, OrganisationPartenaireId organisation,
                                                PermissionsEffectivesVue restreintes) {
        return organisations.estFournisseur(requete.locataire(), organisation)
                ? restreintes.rattacheesAuFournisseur(organisation.valeur())
                : restreintes.rattacheesAuPrestataire(organisation.valeur());
    }
}
