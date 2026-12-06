package ca.vinaitsolution.vinafoodservice.pilotage.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.pilotage.application.commande.RemplacerParametresAlertesCommande;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ReferencesAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.application.validator.ParametresAlertesValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.SitePilotageVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.VersionAlertesVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.ParametresAlertesHorsPortee;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NiveauCritique;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.PermissionPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAlerte;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Remplace les paramètres des alertes du tenant sur la version lue (EF-47, ADR 0040) : réservé à qui configure les alertes sur tout
 * le tenant ; toutes les erreurs par champ, puis l'écriture conditionnelle ; le remplacement est consigné au journal de
 * configuration.
 */
public class RemplacerParametresAlertesGestionnaire {

    private final ParametresAlertesRepository parametres;
    private final ReferencesAlertes references;
    private final PorteeUtilisateur portee;
    private final Horloge horloge;

    public RemplacerParametresAlertesGestionnaire(ParametresAlertesRepository parametres, ReferencesAlertes references,
                                                  PorteeUtilisateur portee, Horloge horloge) {
        this.parametres = Objects.requireNonNull(parametres, "parametres");
        this.references = Objects.requireNonNull(references, "references");
        this.portee = Objects.requireNonNull(portee, "portee");
        this.horloge = Objects.requireNonNull(horloge, "horloge");
    }

    /**
     * @throws ParametresAlertesHorsPortee si {@code pilotage.alertes.configurer} ne vaut pas sur tout le tenant
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee         sur chaque réglage et niveau
     * @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente   si la version lue est dépassée
     */
    @ModificationConfiguration(domaine = "pilotage.alertes.remplacer")
    public VersionAlertesVue traiter(RemplacerParametresAlertesCommande commande) {
        if (portee.installationsAutorisees(PermissionPilotage.CONFIGURER_ALERTES.code()).isPresent()) {
            throw new ParametresAlertesHorsPortee();
        }
        ParametresAlertes.Configuration configuration = configuration(commande.locataire(), commande.saisie());
        ParametresAlertes courants = parametres.charger(commande.locataire())
                .orElseGet(() -> ParametresAlertes.parDefaut(commande.locataire()));
        courants.remplacer(configuration, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        parametres.enregistrer(courants, commande.versionLue());
        return new VersionAlertesVue(courants.revision().version().numero());
    }

    private ParametresAlertes.Configuration configuration(LocataireId locataire, RemplacerParametresAlertesCommande.Saisie saisie) {
        ErreursValidation erreurs = new ErreursValidation();
        List<ReglageAlerte> reglages = ParametresAlertesValidation.reglages(saisie.reglages(), erreurs);
        List<NiveauCritique> niveaux = ParametresAlertesValidation.niveaux(saisie.niveaux(), connus(locataire, saisie), erreurs);
        erreurs.verifier();
        return ParametresAlertes.Configuration.saisie(reglages, niveaux);
    }

    private ParametresAlertesValidation.Connus connus(LocataireId locataire, RemplacerParametresAlertesCommande.Saisie saisie) {
        Set<UUID> demandees = saisie.niveaux().stream().map(RemplacerParametresAlertesCommande.NiveauSaisi::denree)
                .flatMap(Optional::stream).collect(Collectors.toSet());
        return new ParametresAlertesValidation.Connus(references.denrees().denrees(locataire, demandees).keySet(),
                references.sites().sites(locataire).stream().map(SitePilotageVue::id).collect(Collectors.toSet()));
    }
}
