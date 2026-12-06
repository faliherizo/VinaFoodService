package ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.production.application.commande.EnregistrerSurplusCommande;
import ca.vinaitsolution.vinafoodservice.production.application.port.LieuxProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.MetsProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.ReferencesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.service.EnvironnementProduction;
import ca.vinaitsolution.vinafoodservice.production.application.service.VerificationsProduction;
import ca.vinaitsolution.vinafoodservice.production.application.vue.LieuProductionVue;
import ca.vinaitsolution.vinafoodservice.production.application.vue.MetsProductionVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.ParametresProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Production;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Surplus;
import ca.vinaitsolution.vinafoodservice.production.domaine.evenement.SurplusDisponible;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ParametresProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.SurplusRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.ProductionId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Repas;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SurplusId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.TypeRepasId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Inscrit un surplus au registre (EF-45, séquence S6) : toutes les erreurs par champ ; la date limite vaut, sans saisie, le jour
 * du repas plus la durée de conservation du tenant ; le surplus se rattache à la production du même repas et du même mets si elle
 * existe ; {@link SurplusDisponible} est publié pour le réemploi (VF-19) et les alertes (VF-14).
 */
public class EnregistrerSurplusGestionnaire {

    static final String PREFIXE = "production.surplus";
    static final String SITE_INCONNU = PREFIXE + ".site-inconnu";
    static final String TYPE_INCONNU = PREFIXE + ".type-repas-inconnu";
    static final String METS_INCONNU = PREFIXE + ".mets-inconnu";
    static final String PORTIONS_INVALIDES = PREFIXE + ".portions-invalides";
    static final String LIEU_INCONNU = PREFIXE + ".lieu-inconnu";
    /** Un surplus s'inscrit le jour du repas ou dans la semaine qui suit. */
    static final int JOURS_EN_ARRIERE = 7;

    private final Depots depots;
    private final VerificationsProduction verifications;
    private final Sources sources;
    private final EnvironnementProduction environnement;

    /** Registre des surplus, productions (rattachement) et paramètres (durée de conservation). */
    public record Depots(SurplusRepository surplus, ProductionRepository productions, ParametresProductionRepository parametres) {

        public Depots {
            Objects.requireNonNull(surplus, "surplus");
            Objects.requireNonNull(productions, "productions");
            Objects.requireNonNull(parametres, "parametres");
        }
    }

    /** Mets du bottin et lieux de stockage des sites. */
    public record Sources(MetsProduction mets, LieuxProduction lieux) {

        public Sources {
            Objects.requireNonNull(mets, "mets");
            Objects.requireNonNull(lieux, "lieux");
        }
    }

    public EnregistrerSurplusGestionnaire(Depots depots, VerificationsProduction verifications, Sources sources,
                                          EnvironnementProduction environnement) {
        this.depots = depots;
        this.verifications = verifications;
        this.sources = sources;
        this.environnement = environnement;
    }

    public SurplusId traiter(EnregistrerSurplusCommande commande) {
        EnregistrerSurplusCommande.Mets saisi = commande.mets();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<SiteId> site = verifications.siteAccessible(commande.locataire(), saisi.siteId());
        if (site.isEmpty()) {
            erreurs.ajouter("siteId", SITE_INCONNU);
        }
        environnement.erreurJour(saisi.jour(), JOURS_EN_ARRIERE, 0, PREFIXE).ifPresent(code -> erreurs.ajouter("jour", code));
        if (!verifications.estEnVigueur(commande.locataire(), ReferencesProduction.ROLE_REPAS, saisi.typeRepasId())) {
            erreurs.ajouter("typeRepasId", TYPE_INCONNU);
        }
        Optional<MetsProductionVue> mets = saisi.recetteId().map(RecetteId::new)
                .flatMap(recette -> Optional.ofNullable(sources.mets().parIdentifiants(commande.locataire(), Set.of(recette)).get(recette)));
        if (mets.isEmpty()) {
            erreurs.ajouter("recetteId", METS_INCONNU);
        }
        Optional<Quantite> portions = erreurs.champ(() -> Quantite.lire(saisi.portions(), true, "portions", PORTIONS_INVALIDES));
        Optional<LieuProductionVue> lieu = lieu(commande, site, erreurs);
        erreurs.verifier();
        Repas repas = new Repas(site.orElseThrow(), saisi.jour().orElseThrow(), new TypeRepasId(saisi.typeRepasId().orElseThrow()));
        return inscrire(commande, new Surplus.Mets(repas, new RecetteId(mets.orElseThrow().id()), mets.orElseThrow().nom()),
                portions.orElseThrow(), lieu.orElseThrow());
    }

    private Optional<LieuProductionVue> lieu(EnregistrerSurplusCommande commande, Optional<SiteId> site, ErreursValidation erreurs) {
        Optional<UUID> lieuId = commande.conservation().lieuId();
        Optional<LieuProductionVue> lieu = site.flatMap(connu -> lieuId.flatMap(id -> sources.lieux().lieux(commande.locataire(), connu)
                .stream().filter(candidat -> candidat.id().equals(id)).findFirst()));
        if (lieu.isEmpty()) {
            erreurs.ajouter("lieuId", LIEU_INCONNU);
        }
        return lieu;
    }

    private SurplusId inscrire(EnregistrerSurplusCommande commande, Surplus.Mets mets, Quantite portions, LieuProductionVue lieu) {
        LocalDate jour = mets.repas().jour();
        LocalDate limite = commande.conservation().utiliserAuPlusTard().orElseGet(() -> jour.plusDays(
                depots.parametres().charger(commande.locataire()).orElseGet(() -> ParametresProduction.parDefaut(commande.locataire()))
                        .reglage().conservation().jours()));
        Optional<ProductionId> production = depots.productions().duJour(commande.locataire(), mets.repas().site(), jour).stream()
                .filter(candidate -> candidate.mets().repas().equals(mets.repas()) && candidate.mets().recette().equals(mets.recette()))
                .map(Production::id).findFirst();
        Surplus surplus = new Surplus(new SurplusId(environnement.generateur().nouveau()), commande.locataire(), mets, portions,
                new Surplus.Conservation(limite, new LieuId(lieu.id()), lieu.nom()), production,
                environnement.saisie(commande.auteur()));
        depots.surplus().ajouter(surplus);
        environnement.publicateur().publier(new SurplusDisponible(surplus.locataire(), surplus.id().valeur(),
                mets.repas().site().valeur(), mets.recette().valeur(), portions.valeur(), limite));
        return surplus.id();
    }
}
