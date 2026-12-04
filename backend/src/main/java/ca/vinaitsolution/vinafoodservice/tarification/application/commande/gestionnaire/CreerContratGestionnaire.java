package ca.vinaitsolution.vinafoodservice.tarification.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.tarification.application.commande.CreerContratCommande;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.PorteeTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.port.ReferencesTarification;
import ca.vinaitsolution.vinafoodservice.tarification.application.vue.ReferenceVue;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.entite.Contrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.port.ContratRepository;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.ContratId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.FournisseurId;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.NumeroContrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PeriodeContrat;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.PermissionTarification;
import ca.vinaitsolution.vinafoodservice.tarification.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Crée un contrat d'approvisionnement (VF-03, CA-9 ; EF-43) : fournisseur et sites du tenant, numéro unique, période ; toutes les
 * erreurs par champ, ensemble. La création est consignée au journal de configuration.
 */
public class CreerContratGestionnaire {

    static final String FOURNISSEUR_INCONNU = "tarification.contrat.fournisseur-inconnu";
    static final String SITE_INCONNU = "tarification.contrat.site-inconnu";
    static final String SITE_EN_DOUBLE = "tarification.contrat.site-en-double";
    static final String PERIODE_INVALIDE = "tarification.contrat.periode-invalide";

    private final ContratRepository contrats;
    private final ReferencesTarification references;
    private final PorteeTarification portee;
    private final Outils outils;

    /** Identifiants et horloge. */
    public record Outils(GenerateurIdentifiant generateur, Horloge horloge) {
    }

    public CreerContratGestionnaire(ContratRepository contrats, ReferencesTarification references, PorteeTarification portee,
                                    Outils outils) {
        this.contrats = contrats;
        this.references = references;
        this.portee = portee;
        this.outils = outils;
    }

    @ModificationConfiguration(domaine = "tarification.contrat.creer")
    public ContratId traiter(CreerContratCommande commande) {
        portee.exiger(PermissionTarification.ECRIRE);
        Contrat.Entete entete = entete(commande);
        Set<SiteId> sites = commande.saisie().siteIds().stream().map(SiteId::new).collect(Collectors.toSet());
        Contrat contrat = Contrat.creer(entete, sites, commande.auteur(), outils.horloge().maintenant());
        contrats.ajouter(contrat);
        return contrat.entete().id();
    }

    /** Fournisseur, numéro, période et sites vérifiés ; toutes les erreurs sont rendues ensemble, par champ. */
    private Contrat.Entete entete(CreerContratCommande commande) {
        CreerContratCommande.Saisie saisie = commande.saisie();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<UUID> fournisseur = saisie.fournisseurId().filter(id -> connu(references.fournisseurs(commande.locataire()), id));
        if (fournisseur.isEmpty()) {
            erreurs.ajouter("fournisseurId", FOURNISSEUR_INCONNU);
        }
        Optional<NumeroContrat> numero = erreurs.champ(() -> new NumeroContrat(saisie.numero()));
        Optional<PeriodeContrat> periode = periode(saisie.debut(), saisie.fin(), erreurs);
        verifierSites(commande.locataire(), saisie.siteIds(), erreurs);
        erreurs.verifier();
        return new Contrat.Entete(new ContratId(outils.generateur().nouveau()), commande.locataire(),
                new FournisseurId(fournisseur.orElseThrow()), new Contrat.Conditions(numero.orElseThrow(), periode.orElseThrow()));
    }

    private static Optional<PeriodeContrat> periode(Optional<LocalDate> debut, Optional<LocalDate> fin, ErreursValidation erreurs) {
        if (debut.isEmpty()) {
            erreurs.ajouter("debut", PERIODE_INVALIDE);
        }
        if (fin.isEmpty()) {
            erreurs.ajouter("fin", PERIODE_INVALIDE);
        }
        return debut.isPresent() && fin.isPresent() ? erreurs.champ(() -> new PeriodeContrat(debut.get(), fin.get())) : Optional.empty();
    }

    private static boolean connu(List<ReferenceVue> references, UUID id) {
        return references.stream().map(ReferenceVue::id).anyMatch(id::equals);
    }

    /** Sites du tenant, chacun une seule fois : un doublon est une erreur de saisie, pas une fusion silencieuse. */
    private void verifierSites(LocataireId locataire, List<UUID> sites, ErreursValidation erreurs) {
        List<ReferenceVue> connus = references.sites(locataire);
        if (!sites.stream().allMatch(site -> connu(connus, site))) {
            erreurs.ajouter("siteIds", SITE_INCONNU);
        }
        if (sites.stream().distinct().count() != sites.size()) {
            erreurs.ajouter("siteIds", SITE_EN_DOUBLE);
        }
    }
}
