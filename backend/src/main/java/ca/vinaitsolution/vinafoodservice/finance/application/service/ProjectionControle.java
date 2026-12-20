package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.port.ControlePrixLecture;
import ca.vinaitsolution.vinafoodservice.finance.application.port.SitesFinance;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LigneControleeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.LigneDemandeeVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ParametresControleVue;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.SiteFinanceVue;
import ca.vinaitsolution.vinafoodservice.finance.domaine.entite.FactureFournisseur;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.FactureId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LigneControlee;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.PerimetreControle;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.ReponseDemandes;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Projection des lignes contrôlées en vues (VF-21) : noms des sites du tenant, demande non refusée qui porte déjà chaque ligne (un
 * fournisseur rattaché ne voit jamais un brouillon) et tolérances en vigueur, lues sans jamais modifier le contrôle lui-même.
 */
public record ProjectionControle(ControlePrixLecture lecture, SitesFinance sites) {

    /**
     * Paramètres par défaut d'un tenant qui ne les a jamais enregistrés : aucune tolérance, aucun seuil de double contrôle, l'acheteur et
     * le fournisseur répondent aux demandes.
     */
    public static final ParametresControleVue PAR_DEFAUT = new ParametresControleVue(new BigDecimal("0.00"), new BigDecimal("0.00"),
            Optional.empty(), ReponseDemandes.PAR_DEFAUT.name(), 0);

    public ParametresControleVue parametres(LocataireId locataire) {
        return lecture.parametres(locataire).orElse(PAR_DEFAUT);
    }

    public List<LigneControleeVue> lignes(LocataireId locataire, List<ControleFactures.FactureControlee> controlees,
                                          PerimetreControle perimetre, BigDecimal toleranceMontant) {
        if (controlees.isEmpty()) {
            return List.of();
        }
        Set<FactureId> ids = controlees.stream().map(controlee -> controlee.facture().id()).collect(Collectors.toSet());
        Map<String, LigneDemandeeVue> demandees = lecture.lignesDemandees(locataire, ids).stream()
                .filter(ligne -> perimetre.nature() != PerimetreControle.Nature.FOURNISSEUR || ligne.etat() != EtatAjustement.BROUILLON)
                .collect(Collectors.toMap(ligne -> cle(ligne.facture(), ligne.denree()), Function.identity(), (une, autre) -> une));
        Map<UUID, String> nomsSites = sites.sites(locataire).stream().collect(Collectors.toMap(SiteFinanceVue::id, SiteFinanceVue::nom));
        Contexte contexte = new Contexte(nomsSites, demandees, toleranceMontant);
        return controlees.stream().flatMap(controlee -> controlee.lignes().stream().map(ligne -> vue(controlee, ligne, contexte))).toList();
    }

    /** Noms des sites, demandes en cours par (facture, denrée) et tolérance en dollars du tenant. */
    private record Contexte(Map<UUID, String> nomsSites, Map<String, LigneDemandeeVue> demandees, BigDecimal toleranceMontant) {
    }

    private static LigneControleeVue vue(ControleFactures.FactureControlee controlee, LigneControlee ligne, Contexte contexte) {
        FactureFournisseur facture = controlee.facture();
        FactureFournisseur.Entete entete = facture.entete();
        UUID site = entete.site().valeur();
        LigneControleeVue.Facture enTete = new LigneControleeVue.Facture(facture.id().valeur(), entete.emission().numero().valeur(),
                new LigneControleeVue.Fournisseur(entete.fournisseur().valeur(), entete.fournisseurNom()),
                new LigneControleeVue.Site(site, contexte.nomsSites().getOrDefault(site, "")), entete.emission().date(),
                entete.commande().numero(), entete.devise().code(), controlee.reception().livreeLe(), controlee.reception().estAttestee());
        LigneControleeVue.Article article = new LigneControleeVue.Article(ligne.ligne().denree().valeur(), ligne.ligne().designation(),
                ligne.ligne().quantite(), ligne.ligne().prix());
        LigneControleeVue.Controle verdict = new LigneControleeVue.Controle(ligne.statut(), ligne.facteurs(),
                new LigneControleeVue.Tolerances(ligne.tolerancePourcentage(), contexte.toleranceMontant()), ligne.ecart(), ligne.suite());
        Optional<LigneControleeVue.DemandeEnCours> demande = Optional.ofNullable(contexte.demandees()
                .get(cle(facture.id().valeur(), ligne.ligne().denree().valeur())))
                .map(porte -> new LigneControleeVue.DemandeEnCours(porte.demande(), porte.numero(), porte.nature(), porte.etat()));
        return new LigneControleeVue(enTete, article, verdict, demande);
    }

    private static String cle(UUID facture, UUID denree) {
        return facture + "/" + denree;
    }
}
