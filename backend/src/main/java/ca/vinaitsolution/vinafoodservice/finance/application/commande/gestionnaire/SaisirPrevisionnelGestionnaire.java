package ca.vinaitsolution.vinafoodservice.finance.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.SaisirPrevisionnelCommande;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.service.PorteeBudgets;
import ca.vinaitsolution.vinafoodservice.finance.domaine.exception.SiteIntrouvable;
import ca.vinaitsolution.vinafoodservice.finance.domaine.port.PrevisionnelRepository;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PermissionBudget;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PrevisionnelSaisi;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SemaineIso;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Inscrit le prévisionnel hebdomadaire d'un site saisi par son prestataire (VF-22, EF-52) : le site doit exister et être dans la portée
 * de {@code finance.previsionnel.saisir} ; la saisie la plus récente remplace le coût prévu calculé de la semaine.
 */
public class SaisirPrevisionnelGestionnaire {

    private final PrevisionnelRepository previsionnels;
    private final SitesFinance sites;
    private final Services services;

    /** Portée et horloge. */
    public record Services(PorteeBudgets portee, Horloge horloge) {
    }

    public SaisirPrevisionnelGestionnaire(PrevisionnelRepository previsionnels, SitesFinance sites, Services services) {
        this.previsionnels = previsionnels;
        this.sites = sites;
        this.services = services;
    }

    public void traiter(SaisirPrevisionnelCommande commande) {
        services.portee().sites(PermissionBudget.PREVISIONNEL);
        SiteId site = new SiteId(commande.site());
        if (!services.portee().couvre(PermissionBudget.PREVISIONNEL, site) || sites.site(commande.locataire(), site).isEmpty()) {
            throw new SiteIntrouvable();
        }
        ErreursValidation erreurs = new ErreursValidation();
        Optional<SemaineIso> semaine = erreurs.champ(() -> SemaineIso.lire(commande.semaine()));
        Optional<BigDecimal> montant = erreurs.champ(() -> PrevisionnelSaisi.exiger(commande.montant()));
        erreurs.verifier();
        previsionnels.inscrire(commande.locataire(), new PrevisionnelSaisi(site, semaine.orElseThrow(), montant.orElseThrow(),
                new Acte(commande.auteur(), services.horloge().maintenant())));
    }
}
