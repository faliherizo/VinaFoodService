package ca.vinaitsolution.vinafoodservice.approvisionnement.infrastructure.pdf.adaptateur;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.RenduBonPdf;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.BonCommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.LigneCommandeVue;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf.ArchivagePdf;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf.DocumentPdf;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf.PolicesPdf;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf.RedactionPdf;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf.StructurePdf;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * Bon de commande en PDF/A-2b et PDF/UA (ADR 0028) : titre, fournisseur, site, période et livraison, puis une ligne par denrée
 * commandée (les lignes à zéro ne figurent pas au bon). Textes et nombres dans la langue demandée ; la graine (commande et moment de
 * l'envoi) rend le document reproductible octet pour octet.
 */
@Component
public class RenduBonPdfAdaptateur implements RenduBonPdf {

    private static final String PREFIXE = "approvisionnement.bon.";
    private static final List<String> COLONNES = List.of("denree", "code", "format", "quantite", "prix", "montant");

    private static final String POLICES = "polices/";

    private final MessageSource messages;
    private final String polices;

    @Autowired
    public RenduBonPdfAdaptateur(MessageSource messages) {
        this(messages, POLICES);
    }

    /** {@code polices} : dossier des polices embarquées dans le chemin de classes ; un autre dossier sert à éprouver leur absence. */
    public RenduBonPdfAdaptateur(MessageSource messages, String polices) {
        this.messages = messages;
        this.polices = polices;
    }

    @Override
    public byte[] rendre(BonCommandeVue bon) {
        DocumentPdf document = document(bon);
        try (PDDocument pdf = new PDDocument(); ByteArrayOutputStream sortie = new ByteArrayOutputStream()) {
            StructurePdf structure = StructurePdf.preparer(pdf, document.titre(), document.langue());
            ArchivagePdf.appliquer(pdf, bon.commande().commande().id() + "|" + bon.commande().suivi().decision().envoyeeLe().orElseThrow());
            new RedactionPdf(pdf, PolicesPdf.charger(pdf, police("NotoSans-Regular.ttf"), police("NotoSans-Bold.ttf")), structure)
                    .rediger(document);
            structure.achever();
            pdf.save(sortie);
            return sortie.toByteArray();
        } catch (IOException erreur) {
            throw new UncheckedIOException(erreur);
        }
    }

    DocumentPdf document(BonCommandeVue bon) {
        Locale langue = Locale.forLanguageTag(bon.langue());
        CommandeDetailVue detail = bon.commande();
        CommandeVue commande = detail.commande();
        NumberFormat montants = montants(langue);
        List<String> preambule = Stream.concat(avenant(detail, langue), Stream.of(
                texte(langue, "fournisseur", commande.destination().fournisseur().orElse(commande.destination().fournisseurId().toString())),
                texte(langue, "site", commande.destination().site().orElse(commande.destination().siteId().toString())),
                texte(langue, "periode", detail.periode().du(), detail.periode().au()),
                texte(langue, "livraison", commande.livraisonLe()),
                texte(langue, "total", montants.format(commande.bilan().montant())))).toList();
        List<List<String>> lignes = detail.lignes().stream().filter(ligne -> ligne.commandee().quantite().signum() > 0)
                .map(ligne -> ligne(ligne, langue, montants)).toList();
        return new DocumentPdf(texte(langue, "titre", commande.numero()), bon.langue(), preambule,
                COLONNES.stream().map(colonne -> texte(langue, "colonne." + colonne)).toList(), lignes,
                messages.getMessage(PREFIXE + "pagination", null, langue));
    }

    /** Bon amendé (VF-92) : « Avenant n » et son motif, en tête du préambule ; rien pour le bon d'origine. */
    private Stream<String> avenant(CommandeDetailVue detail, Locale langue) {
        return detail.cycle().avenants().stream().filter(avenant -> avenant.numero() == detail.cycle().avenant()).findFirst()
                .map(courant -> Stream.of(texte(langue, "avenant", courant.numero(), courant.motif()))).orElseGet(Stream::empty);
    }

    private static List<String> ligne(LigneCommandeVue ligne, Locale langue, NumberFormat montants) {
        NumberFormat quantites = NumberFormat.getNumberInstance(langue);
        quantites.setMaximumFractionDigits(3);
        return List.of(ligne.denree().nom(), ligne.article().codeProduit(), ligne.article().format(),
                quantites.format(ligne.commandee().quantite()), montants.format(ligne.commandee().prix()),
                montants.format(ligne.commandee().montant()));
    }

    private static NumberFormat montants(Locale langue) {
        NumberFormat montants = NumberFormat.getNumberInstance(langue);
        montants.setMinimumFractionDigits(2);
        montants.setMaximumFractionDigits(2);
        montants.setRoundingMode(RoundingMode.HALF_UP);
        return montants;
    }

    private String texte(Locale langue, String cle, Object... arguments) {
        return messages.getMessage(PREFIXE + cle, arguments, langue);
    }

    private byte[] police(String fichier) throws IOException {
        try (InputStream source = RenduBonPdfAdaptateur.class.getClassLoader().getResourceAsStream(polices + fichier)) {
            if (source == null) {
                throw new IOException("Police introuvable : " + fichier);
            }
            return source.readAllBytes();
        }
    }
}
