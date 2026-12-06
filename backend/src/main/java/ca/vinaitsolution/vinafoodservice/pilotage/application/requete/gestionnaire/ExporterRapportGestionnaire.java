package ca.vinaitsolution.vinafoodservice.pilotage.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.LectureUniquePilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.RenduRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.requete.ExporterRapportRequete;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.AssemblageRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.ParametresRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.service.RapportProduit;
import ca.vinaitsolution.vinafoodservice.pilotage.application.validator.ParametresRapportValidation;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.ExportVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.RapportCoutsVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.exception.RapportTropVaste;

import java.util.Locale;
import java.util.Objects;

/**
 * Export d'un rapport entier en CSV (sans formule) ou en PDF balisé ; au-delà de {@value #LIGNES_MAX} lignes, refus explicite. Le
 * rapport est lu dans une seule transaction en lecture seule (VF-34b, ADR 0163), mis en forme hors de celle-ci.
 */
public class ExporterRapportGestionnaire {

    public static final int LIGNES_MAX = 5_000;
    static final String CSV = "text/csv;charset=UTF-8";
    static final String PDF = "application/pdf";

    private final AssemblageRapport assemblage;
    private final RenduRapport rendu;
    private final LectureUniquePilotage lecture;

    public ExporterRapportGestionnaire(AssemblageRapport assemblage, RenduRapport rendu, LectureUniquePilotage lecture) {
        this.assemblage = Objects.requireNonNull(assemblage, "assemblage");
        this.rendu = Objects.requireNonNull(rendu, "rendu");
        this.lecture = Objects.requireNonNull(lecture, "lecture");
    }

    @LectureComposeeBornee(borne = "celles du rapport ; ≤ 5 000 lignes exportées")
    public ExportVue traiter(ExporterRapportRequete requete) {
        ParametresRapport parametres = ParametresRapportValidation.rapport(requete.parametres());
        RapportProduit produit = lecture.lire(() -> assemblage.produire(requete.locataire(), parametres, requete.langue()));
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
