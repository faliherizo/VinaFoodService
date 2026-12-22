package ca.vinaitsolution.vinafoodservice.finance.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.finance.application.service.ContexteBudgets;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.critere.CriteresEcritures;
import ca.vinaitsolution.vinafoodservice.finance.application.port.EcrituresLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerComptesAPayerRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.requete.ListerEcrituresRequete;
import ca.vinaitsolution.vinafoodservice.finance.application.service.SitesBudgets;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.CompteAPayerVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.EcritureVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Exercice;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Journal financier et comptes à payer d'un exercice (VF-22, EF-51), paginés, limités aux sites de la portée de
 * {@code finance.budget.lire} et nommés par l'organisation.
 */
public class ListerEcrituresGestionnaire {

    private final EcrituresLecture lecture;
    private final SitesBudgets sites;
    private final ContexteBudgets services;

    public ListerEcrituresGestionnaire(EcrituresLecture lecture, SitesBudgets sites, ContexteBudgets services) {
        this.lecture = lecture;
        this.sites = sites;
        this.services = services;
    }

    public Page<EcritureVue> traiter(ListerEcrituresRequete requete) {
        CriteresEcritures criteres = criteres(requete.filtre(), true);
        Map<UUID, String> noms = sites.noms(requete.locataire());
        return lecture.ecritures(requete.locataire(), criteres, requete.pagination())
                .convertir(ecriture -> ecriture.avecSiteNom(nom(noms, ecriture.lieu().siteId())));
    }

    public Page<CompteAPayerVue> traiter(ListerComptesAPayerRequete requete) {
        CriteresEcritures criteres = criteres(requete.filtre(), false);
        LocataireId locataire = requete.locataire();
        Map<UUID, String> noms = sites.noms(locataire);
        return lecture.comptesAPayer(locataire, criteres, requete.pagination())
                .convertir(compte -> compte.avecSiteNom(nom(noms, compte.lieu().siteId())));
    }

    private CriteresEcritures criteres(ListerEcrituresRequete.Filtre filtre, boolean avecNature) {
        ErreursValidation erreurs = new ErreursValidation();
        Optional<Exercice> exercice = erreurs.champ(() -> new Exercice(filtre.exercice()
                .orElse(services.horloge().aujourdhui().getYear())));
        Optional<NatureEcriture> nature = avecNature ? erreurs.champ(() -> CriteresEcritures.nature(filtre.nature())).flatMap(trouve -> trouve)
                : Optional.empty();
        erreurs.verifier();
        return new CriteresEcritures(exercice.orElseThrow(), filtre.site().map(SiteId::new), nature,
                services.portee().sites(PermissionBudget.LIRE), services.portee().prestataire());
    }

    private static String nom(Map<UUID, String> noms, UUID site) {
        return noms.getOrDefault(site, "");
    }
}
