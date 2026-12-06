package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.RenduRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.ExporterRapportRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.AssemblageRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.RapportProduit;
import ca.vinaitsolution.vinafoodservice.pilotage.application.validator.ParametresRapportValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ExportVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.RapportCoutsVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RapportTropVaste;

import java.util.Locale;
import java.util.Objects;

/** Export d'un rapport entier en CSV (sans formule) ou en PDF balisé ; au-delà de {@value #LIGNES_MAX} lignes, refus explicite. */
public class ExporterRapportGestionnaire {

    public static final int LIGNES_MAX = 5_000;
    static final String CSV = "text/csv;charset=UTF-8";
    static final String PDF = "application/pdf";

    private final AssemblageRapport assemblage;
    private final RenduRapport rendu;

    public ExporterRapportGestionnaire(AssemblageRapport assemblage, RenduRapport rendu) {
        this.assemblage = Objects.requireNonNull(assemblage, "assemblage");
        this.rendu = Objects.requireNonNull(rendu, "rendu");
    }

    @LectureComposeeBornee(borne = "celles du rapport ; ≤ 5 000 lignes exportées")
    public ExportVue traiter(ExporterRapportRequete requete) {
        RapportProduit produit = assemblage.produire(requete.locataire(), ParametresRapportValidation.rapport(requete.parametres()),
                requete.langue());
        if (produit.lignes().size() > LIGNES_MAX) {
            throw new RapportTropVaste();
        }
        int taille = Math.max(produit.lignes().size(), 1);
        RapportCoutsVue rapport = produit.vue(new Page<>(produit.lignes(), 1, taille, produit.lignes().size()));
        String nom = "rapport-couts-" + produit.parametres().rapport().name().toLowerCase(Locale.ROOT) + "-"
                + produit.parametres().a().debut();
        return requete.format() == ExporterRapportRequete.Format.CSV
                ? new ExportVue(nom + ".csv", CSV, rendu.csv(rapport, requete.langue()))
                : new ExportVue(nom + ".pdf", PDF, rendu.pdf(rapport, requete.langue()));
    }
}
