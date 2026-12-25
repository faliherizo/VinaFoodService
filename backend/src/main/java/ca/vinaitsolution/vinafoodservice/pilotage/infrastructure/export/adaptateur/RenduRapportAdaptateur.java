package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.export.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.export.CelluleExport;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.export.EcritureFichier;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.export.FichierTableur;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.export.TableExport;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf.ArchivagePdf;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf.DocumentPdf;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf.PolicesPdf;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf.RedactionPdf;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf.StructurePdf;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.RenduRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.LigneRapportVue;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.RapportCoutsVue;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.Attribution;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.LigneRapport;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeRapport;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Rapport mis en forme dans la langue demandée (VF-24) : CSV du socle (UTF-8 avec marque, point-virgule, cellule texte commençant
 * par {@code = + - @} neutralisée) et PDF/A-2b balisé PDF/UA du socle (ADR 0028). Mêmes colonnes dans les deux formats : celles de
 * la période A, puis, en comparaison, la période B, l'écart et son attribution ; la ligne de total termine le tableau. Un rapport
 * sans quantité (achats, valeur d'inventaire) n'a ni quantité ni coût unitaire ; le coût par convive nomme ses présences (VF-51).
 */
@Component
public class RenduRapportAdaptateur implements RenduRapport {

    private static final String PREFIXE = "pilotage.export.";
    private static final String POLICE = "polices/NotoSans-Regular.ttf";
    private static final String POLICE_GRASSE = "polices/NotoSans-Bold.ttf";

    private final MessageSource messages;

    public RenduRapportAdaptateur(MessageSource messages) {
        this.messages = messages;
    }

    @Override
    public byte[] csv(RapportCoutsVue rapport, String langue) {
        Textes textes = new Textes(messages, Locale.forLanguageTag(langue));
        return FichierTableur.csv(new TableExport(textes.texte("titre"), new TableExport.Contexte(textes.texte("contexte"),
                contexte(rapport, textes)), entetes(rapport, textes), lignes(rapport, textes)));
    }

    @Override
    public byte[] pdf(RapportCoutsVue rapport, String langue) {
        Textes textes = new Textes(messages, Locale.forLanguageTag(langue));
        DocumentPdf document = new DocumentPdf(textes.texte("titre"), langue, contexte(rapport, textes).stream()
                .map(paire -> String.join(" : ", paire)).toList(), entetes(rapport, textes), lignes(rapport, textes).stream()
                .map(ligne -> ligne.stream().map(CelluleExport::texte).toList()).toList(), textes.texte("pagination"));
        return EcritureFichier.octets(sortie -> {
            try (PDDocument pdf = new PDDocument()) {
                StructurePdf structure = StructurePdf.preparer(pdf, document.titre(), langue);
                ArchivagePdf.appliquer(pdf, document.titre() + rapport.cadre() + langue);
                new RedactionPdf(pdf, PolicesPdf.charger(pdf, police(POLICE), police(POLICE_GRASSE)), structure).rediger(document);
                structure.achever();
                pdf.save(sortie);
            }
        });
    }

    static List<List<String>> contexte(RapportCoutsVue rapport, Textes textes) {
        RapportCoutsVue.Cadre cadre = rapport.cadre();
        List<List<String>> lignes = new ArrayList<>(List.of(
                List.of(textes.texte("rapport"), textes.texte("rapport." + cadre.rapport().name())),
                List.of(textes.texte("periodicite"), textes.texte("periodicite." + cadre.periodicite().name())),
                List.of(textes.texte("axe"), textes.texte("axe." + cadre.axe().name())),
                List.of(textes.texte("periodeA"), cadre.periodes().a().debut() + " – " + cadre.periodes().a().fin())));
        cadre.periodes().b().ifPresent(b -> lignes.add(List.of(textes.texte("periodeB"), b.debut() + " – " + b.fin())));
        lignes.add(List.of(textes.texte("references"), rapport.explication().referenceA()
                + rapport.explication().referenceB().map(jour -> " / " + jour).orElse("")));
        lignes.add(List.of(textes.texte("metsNonChiffres"), String.valueOf(rapport.explication().lacunes().metsNonChiffres())));
        lignes.add(List.of(textes.texte("pertesNonValorisees"), String.valueOf(rapport.explication().lacunes().pertesNonValorisees())));
        lignes.add(List.of(textes.texte("repasExclus"), String.valueOf(rapport.explication().lacunes().repasExclus())));
        lignes.add(List.of(textes.texte("joursPresencesPrevues"),
                String.valueOf(rapport.explication().lacunes().joursPresencesPrevues())));
        lignes.add(List.of(textes.texte("tranches"), String.valueOf(rapport.explication().tranches())));
        return lignes;
    }

    static List<String> entetes(RapportCoutsVue rapport, Textes textes) {
        List<String> entetes = new ArrayList<>(List.of(textes.texte("axe." + rapport.cadre().axe().name())));
        entetes.addAll(entetesPeriode(rapport.cadre().rapport(), "A", textes));
        if (rapport.cadre().periodes().b().isPresent()) {
            entetes.addAll(entetesPeriode(rapport.cadre().rapport(), "B", textes));
            Stream.of("ecart", "ecartPourcentage").map(textes::texte).forEach(entetes::add);
            if (rapport.cadre().rapport().estAttribuable()) {
                Stream.of("prix", "ingredients", "recettes").map(textes::texte).forEach(entetes::add);
            }
        }
        return entetes;
    }

    /** Montant, quantité et coût unitaire nommés selon le rapport (portions, présences ou aucun), puis la marque du montant minimal. */
    private static List<String> entetesPeriode(TypeRapport type, String periode, Textes textes) {
        List<String> entetes = new ArrayList<>(List.of(textes.texte("montant" + periode)));
        if (type.mesureUneQuantite()) {
            String mesure = type.mesureDesPresences() ? "presences" : "portions";
            entetes.add(textes.texte("quantite" + periode + "." + mesure));
            entetes.add(textes.texte("coutUnitaire" + periode + "." + mesure));
        }
        entetes.add(textes.texte("partiel" + periode));
        return entetes;
    }

    static List<List<CelluleExport>> lignes(RapportCoutsVue rapport, Textes textes) {
        List<List<CelluleExport>> lignes = new ArrayList<>(rapport.lignes().elements().stream()
                .map(ligne -> ligne(rapport, ligne, libelle(rapport, ligne, textes), textes)).toList());
        lignes.add(ligne(rapport, rapport.total(), textes.texte("total"), textes));
        return lignes;
    }

    private static List<CelluleExport> ligne(RapportCoutsVue rapport, LigneRapportVue ligne, String libelle, Textes textes) {
        List<CelluleExport> cellules = new ArrayList<>(List.of(CelluleExport.de(libelle)));
        TypeRapport type = rapport.cadre().rapport();
        cellules.addAll(valeurs(type, ligne.valeurs().a(), textes));
        ligne.valeurs().b().ifPresent(b -> cellules.addAll(valeurs(type, b, textes)));
        ligne.valeurs().ecart().ifPresent(ecart -> cellules.addAll(List.of(CelluleExport.nombre(ecart.montant()),
                nombre(ecart.pourcentage()))));
        if (rapport.cadre().periodes().b().isPresent() && rapport.cadre().rapport().estAttribuable()) {
            Attribution attribution = ligne.valeurs().attribution().orElse(Attribution.NULLE);
            cellules.addAll(List.of(CelluleExport.nombre(attribution.prix()), CelluleExport.nombre(attribution.ingredients()),
                    CelluleExport.nombre(attribution.recettes())));
        }
        return cellules;
    }

    private static List<CelluleExport> valeurs(TypeRapport type, LigneRapport.Valeurs valeurs, Textes textes) {
        List<CelluleExport> cellules = new ArrayList<>(List.of(CelluleExport.nombre(valeurs.montant())));
        if (type.mesureUneQuantite()) {
            cellules.add(CelluleExport.nombre(valeurs.quantite()));
            cellules.add(nombre(valeurs.coutUnitaire()));
        }
        cellules.add(CelluleExport.de(textes.texte(valeurs.estPartiel() ? "oui" : "non")));
        return cellules;
    }

    private static CelluleExport nombre(Optional<BigDecimal> nombre) {
        return nombre.map(CelluleExport::nombre).orElseGet(() -> CelluleExport.de(""));
    }

    static String libelle(RapportCoutsVue rapport, LigneRapportVue ligne, Textes textes) {
        return ligne.libelle().orElseGet(() -> textes.texte("sansLibelle." + rapport.cadre().axe().name()));
    }

    private static byte[] police(String chemin) throws IOException {
        try (InputStream source = RenduRapportAdaptateur.class.getClassLoader().getResourceAsStream(chemin)) {
            return source.readAllBytes();
        }
    }

    /** Textes de l'export dans la langue demandée (clés {@code pilotage.export.*}). */
    record Textes(MessageSource messages, Locale langue) {

        String texte(String cle) {
            return messages.getMessage(PREFIXE + cle, null, langue);
        }
    }
}
