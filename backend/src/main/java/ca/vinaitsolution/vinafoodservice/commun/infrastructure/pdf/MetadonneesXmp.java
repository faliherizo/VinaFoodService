package ca.vinaitsolution.vinafoodservice.commun.infrastructure.pdf;

/**
 * Paquet XMP d'un PDF accessible et archivable (ADR 0028, ADR 0054) : titre ({@code dc:title}, identique à {@code /Info /Title}),
 * langue ({@code dc:language}), identification PDF/A-2b ({@code pdfaid:part 2}, {@code pdfaid:conformance B}) et PDF/UA
 * ({@code pdfuaid:part 1}). Les valeurs sont échappées pour XML.
 */
public final class MetadonneesXmp {

    private static final String MODELE = """
            <?xpacket begin="﻿" id="W5M0MpCehiHzreSzNTczkc9d"?>
            <x:xmpmeta xmlns:x="adobe:ns:meta/">
             <rdf:RDF xmlns:rdf="http://www.w3.org/1999/02/22-rdf-syntax-ns#">
              <rdf:Description rdf:about="" xmlns:dc="http://purl.org/dc/elements/1.1/"
                  xmlns:pdfaid="http://www.aiim.org/pdfa/ns/id/" xmlns:pdfuaid="http://www.aiim.org/pdfua/ns/id/">
               <dc:title><rdf:Alt><rdf:li xml:lang="x-default">%s</rdf:li></rdf:Alt></dc:title>
               <dc:language><rdf:Bag><rdf:li>%s</rdf:li></rdf:Bag></dc:language>
               <pdfaid:part>2</pdfaid:part>
               <pdfaid:conformance>B</pdfaid:conformance>
               <pdfuaid:part>1</pdfuaid:part>
              </rdf:Description>
             </rdf:RDF>
            </x:xmpmeta>
            <?xpacket end="w"?>""";

    private MetadonneesXmp() {
    }

    public static String pour(String titre, String langue) {
        return MODELE.formatted(echapper(titre), echapper(langue));
    }

    static String echapper(String texte) {
        return texte.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
