package ca.vinaitsolution.vinafoodservice.production.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.SaisieTracee;
import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.production.application.commande.EnregistrerProductionCommande;
import ca.vinaitsolution.vinafoodservice.production.application.port.MetsProduction;
import ca.vinaitsolution.vinafoodservice.production.application.port.ReferencesProduction;
import ca.vinaitsolution.vinafoodservice.production.application.service.EnvironnementProduction;
import ca.vinaitsolution.vinafoodservice.production.application.service.VerificationsProduction;
import ca.vinaitsolution.vinafoodservice.production.application.vue.MetsProductionVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.ParametresProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Production;
import ca.vinaitsolution.vinafoodservice.production.domaine.evenement.ProductionEnregistree;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ParametresProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.port.ProductionRepository;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Motif;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.ProductionId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Quantite;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.QuantitesProduction;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Repas;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.Saisie;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SeuilEcart;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.TypeRepasId;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Enregistre la production d'un repas, mets par mets (VF-13) : toutes les erreurs sont rendues ensemble, par champ, et rien n'est
 * écrit tant qu'une ligne est invalide. Une saisie du même repas et du même mets corrige la précédente. Un écart planifié / produit
 * au-delà du seuil du tenant exige un motif (EF-27, EF-63). Chaque produit nouveau ou corrigé publie {@link ProductionEnregistree}.
 */
public class EnregistrerProductionGestionnaire {

    static final String PREFIXE = "production.production";
    static final String SITE_INCONNU = PREFIXE + ".site-inconnu";
    static final String TYPE_INCONNU = PREFIXE + ".type-repas-inconnu";
    static final String LIGNES_INVALIDES = PREFIXE + ".lignes-invalides";
    static final String METS_INCONNU = PREFIXE + ".mets-inconnu";
    static final String METS_EN_DOUBLE = PREFIXE + ".mets-en-double";
    static final String PLANIFIEE_INVALIDE = PREFIXE + ".planifiee-invalide";
    static final String PRODUITE_INVALIDE = PREFIXE + ".produite-invalide";
    static final String SERVIE_INVALIDE = PREFIXE + ".servie-invalide";
    static final String REALISATION_FUTURE = PREFIXE + ".realisation-future";
    static final String MOTIF_REQUIS = PREFIXE + ".motif-requis";
    static final String MOTIF_INVALIDE = PREFIXE + ".motif-invalide";
    static final int LIGNES_MAX = 30;
    static final int JOURS_EN_ARRIERE = 90;
    /** La production se planifie au plus une semaine à l'avance. */
    static final int JOURS_EN_AVANT = 7;

    private final Depots depots;
    private final VerificationsProduction verifications;
    private final MetsProduction mets;
    private final EnvironnementProduction environnement;

    /** Productions et paramètres du tenant. */
    public record Depots(ProductionRepository productions, ParametresProductionRepository parametres) {

        public Depots {
            Objects.requireNonNull(productions, "productions");
            Objects.requireNonNull(parametres, "parametres");
        }
    }

    /** Une ligne lue : le mets, son nom, ses portions et son motif. */
    private record LigneLue(RecetteId recette, String nom, QuantitesProduction quantites, Optional<Motif> motif) {
    }

    public EnregistrerProductionGestionnaire(Depots depots, VerificationsProduction verifications, MetsProduction mets,
                                             EnvironnementProduction environnement) {
        this.depots = depots;
        this.verifications = verifications;
        this.mets = mets;
        this.environnement = environnement;
    }

    @SaisieTracee(nature = "production.repas", objet = {"repas.siteId", "repas.jour", "repas.typeRepasId"}, site = "repas.siteId",
            jour = "repas.jour")
    public void traiter(EnregistrerProductionCommande commande) {
        EnregistrerProductionCommande.Repas saisi = commande.repas();
        ErreursValidation erreurs = new ErreursValidation();
        Optional<SiteId> site = verifications.siteAccessible(commande.locataire(), saisi.siteId());
        if (site.isEmpty()) {
            erreurs.ajouter("siteId", SITE_INCONNU);
        }
        environnement.erreurJour(saisi.jour(), JOURS_EN_ARRIERE, JOURS_EN_AVANT, PREFIXE).ifPresent(code -> erreurs.ajouter("jour", code));
        if (!verifications.estEnVigueur(commande.locataire(), ReferencesProduction.ROLE_REPAS, saisi.typeRepasId())) {
            erreurs.ajouter("typeRepasId", TYPE_INCONNU);
        }
        List<LigneLue> lignes = lireLignes(commande, estFutur(saisi.jour()), erreurs);
        erreurs.verifier();
        enregistrer(commande, new Repas(site.orElseThrow(), saisi.jour().orElseThrow(), new TypeRepasId(saisi.typeRepasId().orElseThrow())),
                lignes);
    }

    private boolean estFutur(Optional<LocalDate> jour) {
        return jour.filter(saisi -> saisi.isAfter(environnement.horloge().aujourdhui())).isPresent();
    }

    private List<LigneLue> lireLignes(EnregistrerProductionCommande commande, boolean futur, ErreursValidation erreurs) {
        List<EnregistrerProductionCommande.Ligne> saisies = commande.lignes();
        if (saisies.isEmpty() || saisies.size() > LIGNES_MAX) {
            erreurs.ajouter("lignes", LIGNES_INVALIDES);
            return List.of();
        }
        Set<RecetteId> demandees = saisies.stream().flatMap(ligne -> ligne.recetteId().stream()).map(RecetteId::new)
                .collect(Collectors.toSet());
        SeuilEcart seuil = depots.parametres().charger(commande.locataire())
                .orElseGet(() -> ParametresProduction.parDefaut(commande.locataire())).reglage().seuil();
        LecteurLigne lecteur = new LecteurLigne(mets.parIdentifiants(commande.locataire(), demandees), seuil, futur, erreurs);
        List<LigneLue> lues = new ArrayList<>();
        for (int rang = 0; rang < saisies.size(); rang++) {
            lecteur.lire(saisies.get(rang), "lignes[" + rang + "].").ifPresent(lues::add);
        }
        return lues;
    }

    private void enregistrer(EnregistrerProductionCommande commande, Repas repas, List<LigneLue> lignes) {
        Saisie saisie = environnement.saisie(commande.auteur());
        Map<RecetteId, Production> existantes = depots.productions().duJour(commande.locataire(), repas.site(), repas.jour()).stream()
                .filter(production -> production.mets().repas().type().equals(repas.type()))
                .collect(Collectors.toMap(production -> production.mets().recette(), production -> production));
        for (LigneLue ligne : lignes) {
            Optional<Production> existante = Optional.ofNullable(existantes.get(ligne.recette()));
            Production production = existante.map(courante -> courante.corrigee(ligne.quantites(), ligne.motif(), saisie))
                    .orElseGet(() -> new Production(new ProductionId(environnement.generateur().nouveau()), commande.locataire(),
                            new Production.Mets(repas, ligne.recette(), ligne.nom()), ligne.quantites(), ligne.motif(), saisie));
            depots.productions().enregistrer(production);
            publierSiProduite(production, existante.flatMap(courante -> courante.quantites().produite()));
        }
    }

    private void publierSiProduite(Production production, Optional<Quantite> precedente) {
        Optional<Quantite> produite = production.quantites().produite();
        if (produite.isEmpty() || produite.equals(precedente)) {
            return;
        }
        Repas repas = production.mets().repas();
        environnement.publicateur().publier(new ProductionEnregistree(production.locataire(), production.id().valeur(),
                new ProductionEnregistree.Repas(repas.site().valeur(), repas.jour(), repas.type().valeur()),
                production.mets().recette().valeur(), produite.get().valeur(), precedente.map(Quantite::valeur)));
    }

    /** Lit les lignes d'une saisie : mets actifs et distincts, portions, motif exigé au-delà du seuil. */
    private static final class LecteurLigne {

        private final Map<RecetteId, MetsProductionVue> actifs;
        private final SeuilEcart seuil;
        private final boolean futur;
        private final ErreursValidation erreurs;
        private final Set<RecetteId> vues = new HashSet<>();

        LecteurLigne(Map<RecetteId, MetsProductionVue> actifs, SeuilEcart seuil, boolean futur, ErreursValidation erreurs) {
            this.actifs = actifs;
            this.seuil = seuil;
            this.futur = futur;
            this.erreurs = erreurs;
        }

        Optional<LigneLue> lire(EnregistrerProductionCommande.Ligne ligne, String prefixe) {
            Optional<MetsProductionVue> lu = mets(ligne.recetteId(), prefixe);
            Optional<QuantitesProduction> quantites = quantites(ligne, prefixe);
            Optional<Motif> motif = quantites.flatMap(lues -> motif(ligne.motifEcart(), lues.exigeMotif(seuil), prefixe));
            if (lu.isEmpty() || quantites.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(new LigneLue(new RecetteId(lu.get().id()), lu.get().nom(), quantites.get(), motif));
        }

        private Optional<MetsProductionVue> mets(Optional<UUID> recetteId, String prefixe) {
            Optional<RecetteId> recette = recetteId.map(RecetteId::new);
            if (recette.isPresent() && !vues.add(recette.get())) {
                erreurs.ajouter(prefixe + "recetteId", METS_EN_DOUBLE);
                return Optional.empty();
            }
            Optional<MetsProductionVue> lu = recette.map(actifs::get);
            if (lu.isEmpty()) {
                erreurs.ajouter(prefixe + "recetteId", METS_INCONNU);
            }
            return lu;
        }

        private Optional<QuantitesProduction> quantites(EnregistrerProductionCommande.Ligne ligne, String prefixe) {
            Optional<Quantite> planifiee = erreurs.champ(() -> Quantite.lire(ligne.planifiee(), false, prefixe + "planifiee",
                    PLANIFIEE_INVALIDE));
            Optional<Optional<Quantite>> produite = facultative(ligne.produite(), prefixe + "produite", PRODUITE_INVALIDE);
            Optional<Optional<Quantite>> servie = facultative(ligne.servie(), prefixe + "servie", SERVIE_INVALIDE);
            if (futur && (ligne.produite() != null || ligne.servie() != null)) {
                erreurs.ajouter(prefixe + "produite", REALISATION_FUTURE);
                return Optional.empty();
            }
            if (planifiee.isEmpty() || produite.isEmpty() || servie.isEmpty()) {
                return Optional.empty();
            }
            try {
                return Optional.of(new QuantitesProduction(planifiee.get(), produite.get(), servie.get()));
            } catch (ValidationEchouee refus) {
                refus.erreurs().forEach(erreur -> erreurs.ajouter(prefixe + erreur.champ(), erreur.code()));
                return Optional.empty();
            }
        }

        /** Vide si la saisie est invalide ; une quantité absente si rien n'est saisi. */
        private Optional<Optional<Quantite>> facultative(BigDecimal saisie, String champ, String code) {
            if (saisie == null) {
                return Optional.of(Optional.empty());
            }
            return erreurs.champ(() -> Quantite.lire(saisie, false, champ, code)).map(Optional::of);
        }

        private Optional<Motif> motif(String saisie, boolean exige, String prefixe) {
            boolean blanc = saisie == null || saisie.isBlank();
            if (blanc && !exige) {
                return Optional.empty();
            }
            String code = blanc ? MOTIF_REQUIS : MOTIF_INVALIDE;
            return erreurs.champ(() -> Motif.lire(saisie, prefixe + "motifEcart", code));
        }
    }
}
