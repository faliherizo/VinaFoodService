package ca.vinaitsolution.vinafoodservice.identite.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RegistreLocataires;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AccesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AppartenanceOrganisationLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.port.OrganisationsPartenaires;
import ca.vinaitsolution.vinafoodservice.identite.application.requete.ResoudrePermissionsRequete;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CibleAppartenance;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.OrganisationPartenaireId;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/**
 * Permissions effectives (MT-07, règle 4) : rôles attribués à l'utilisateur actif, selon son appartenance en vigueur au jour de
 * l'horloge (ADR 0201) — intacts pour le donneur d'ordre, restreints aux sites que dessert aujourd'hui son organisation partenaire et
 * privés de l'administration des accès (ADR 0101, 0107), aucun sans appartenance en vigueur. L'administrateur initial du tenant
 * (MT-01) reçoit en plus l'administration des accès, et elle seule.
 */
public class ResoudrePermissionsGestionnaire {

    public static final String LIRE = "identite.lire";
    public static final String ADMINISTRER = "identite.administrer";
    /** Permissions de l'administration des accès : elles restent au donneur d'ordre (ADR 0107). */
    static final String PREFIXE_ACCES = "identite.";

    /** Appartenance de l'utilisateur au jour de l'horloge, et organisations partenaires qu'elle désigne. */
    public record Appartenances(AppartenanceOrganisationLecture lecture, OrganisationsPartenaires organisations, Horloge horloge) {
    }

    private final AccesLecture lecture;
    private final RegistreLocataires registre;
    private final Appartenances appartenances;

    public ResoudrePermissionsGestionnaire(AccesLecture lecture, RegistreLocataires registre, Appartenances appartenances) {
        this.lecture = lecture;
        this.registre = registre;
        this.appartenances = appartenances;
    }

    public Optional<PermissionsEffectivesVue> traiter(ResoudrePermissionsRequete requete) {
        Optional<PermissionsEffectivesVue> attribuees = lecture.permissionsDe(requete.locataire(), requete.sujet())
                .map(permissions -> selonLAppartenance(requete, permissions));
        if (!registre.estAdministrateurInitial(requete.locataire(), requete.sujet())) {
            return attribuees;
        }
        PermissionsEffectivesVue base = attribuees.orElseGet(PermissionsEffectivesVue::aucune);
        Set<String> toutLeTenant = new HashSet<>(base.toutLeTenant());
        toutLeTenant.addAll(Set.of(LIRE, ADMINISTRER));
        return Optional.of(new PermissionsEffectivesVue(toutLeTenant, base.parInstallation(), base.rattachement()));
    }

    /**
     * Résolue à chaque requête sur l'appartenance en vigueur ce jour : une appartenance ou une affectation qui se termine retire l'accès
     * dès son jour de fin. Le site entier exige l'appartenance positive au donneur d'ordre, jamais son absence (ADR 0201). Un utilisateur
     * d'une organisation partenaire n'administre jamais les accès : il pourrait sinon se rattacher au donneur d'ordre (ADR 0107).
     */
    private PermissionsEffectivesVue selonLAppartenance(ResoudrePermissionsRequete requete, PermissionsEffectivesVue permissions) {
        return appartenances.lecture().cibleDuSujet(requete.locataire(), requete.sujet(), appartenances.horloge().aujourdhui())
                .map(cible -> switch (cible) {
                    case CibleAppartenance.DonneurDOrdre donneurDOrdre -> permissions.duDonneurDOrdre();
                    case CibleAppartenance.Partenaire(OrganisationPartenaireId organisation) -> rattachees(requete, organisation,
                            permissions.sans(permission -> permission.startsWith(PREFIXE_ACCES)).restreintesA(
                                    appartenances.organisations().sitesDesservis(requete.locataire(), organisation)));
                })
                .orElseGet(PermissionsEffectivesVue::sansAppartenance);
    }

    /**
     * Un utilisateur d'un fournisseur porte son fournisseur, qui ouvre ses seules données (ADR 0139) ; celui de toute autre organisation
     * — un prestataire, seule autre nature, ou une organisation inconnue, qui ne dessert alors aucun site — porte son prestataire, qui
     * limite ses lectures du budget à sa part (ADR 0195).
     */
    private PermissionsEffectivesVue rattachees(ResoudrePermissionsRequete requete, OrganisationPartenaireId organisation,
                                                PermissionsEffectivesVue restreintes) {
        return appartenances.organisations().estFournisseur(requete.locataire(), organisation)
                ? restreintes.rattacheesAuFournisseur(organisation.valeur())
                : restreintes.rattacheesAuPrestataire(organisation.valeur());
    }
}
