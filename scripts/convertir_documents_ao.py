#!/usr/bin/env python3
"""
Conversion fidèle des documents de l'appel au marché AM011681 (6500024609) en Markdown.

    python3 scripts/convertir_documents_ao.py

Entrée : docs/6500024609 (AM011681) - Solution de gestion des serv. alim/*  (PDF, DOCX, XLSX : jamais modifiés)
Sortie : docs/AM011681_Dossier_Analyse/00_sources/NN_<nom>.md

- PDF : texte page par page (pdfplumber), pieds de page « Page x de y » retirés, tableaux rendus en Markdown.
- DOCX : pandoc (GFM), tableaux conservés.
- XLSX : une section par feuille, un tableau Markdown par feuille (cellules vides conservées, lignes vides retirées).

Rien n'est résumé ni reformulé : l'analyse vit dans 01_analyse et 02_exigences.
"""
import re
import subprocess
import unicodedata
from pathlib import Path

import openpyxl
import pdfplumber

RACINE = Path(__file__).resolve().parent.parent
SOURCES = next((RACINE / "docs").glob("6500024609*"))
SORTIE = RACINE / "docs" / "AM011681_Dossier_Analyse" / "00_sources"

# Les noms de fichiers ont été encodés en CP437 par l'archive d'origine (é → ‚, è → Š) : on les rétablit pour les titres.
REPARATIONS = {"‚": "é", "Š": "è", "…": "à", "ˆ": "ê"}
PAGE = re.compile(r"^\s*(Page \d+ (de|sur) \d+|\d+\s*/\s*\d+)\s*$", re.IGNORECASE)


def titre(fichier: Path) -> str:
    nom = unicodedata.normalize("NFC", fichier.stem)
    for fautif, juste in REPARATIONS.items():
        nom = nom.replace(fautif, juste)
    return nom


def slug(texte: str) -> str:
    texte = unicodedata.normalize("NFKD", texte).encode("ascii", "ignore").decode()
    return re.sub(r"[^a-z0-9]+", "_", texte.lower()).strip("_")[:70]


def cellule(valeur) -> str:
    return re.sub(r"\s+", " ", str(valeur if valeur is not None else "")).replace("|", "\\|").strip()


def tableau(lignes) -> str:
    lignes = [[cellule(c) for c in ligne] for ligne in lignes if any(cellule(c) for c in ligne)]
    if not lignes:
        return ""
    largeur = max(len(l) for l in lignes)
    lignes = [l + [""] * (largeur - len(l)) for l in lignes]
    entete = "| " + " | ".join(lignes[0]) + " |"
    separateur = "|" + "---|" * largeur
    corps = ["| " + " | ".join(l) + " |" for l in lignes[1:]]
    return "\n".join([entete, separateur, *corps])


def pdf(fichier: Path) -> str:
    parties = []
    with pdfplumber.open(fichier) as document:
        for numero, page in enumerate(document.pages, 1):
            texte = "\n".join(l for l in (page.extract_text() or "").splitlines() if not PAGE.match(l))
            parties.append(f"<!-- page {numero} -->\n\n{texte.strip()}")
            for tableau_page in page.extract_tables():
                rendu = tableau(tableau_page)
                if rendu:
                    parties.append(f"<!-- tableau, page {numero} -->\n\n{rendu}")
    return "\n\n".join(parties)


def docx(fichier: Path) -> str:
    return subprocess.run(["pandoc", str(fichier), "-t", "gfm", "--wrap=none"], check=True, capture_output=True,
                          text=True).stdout


def xlsx(fichier: Path) -> str:
    classeur = openpyxl.load_workbook(fichier, data_only=True)
    parties = []
    for feuille in classeur.worksheets:
        rendu = tableau(feuille.iter_rows(values_only=True))
        parties.append(f"## Feuille « {feuille.title} »\n\n{rendu or '_(vide)_'}")
    return "\n\n".join(parties)


CONVERTISSEURS = {".pdf": pdf, ".docx": docx, ".xlsx": xlsx}


def main() -> None:
    SORTIE.mkdir(parents=True, exist_ok=True)
    fichiers = sorted(f for f in SOURCES.iterdir() if f.suffix.lower() in CONVERTISSEURS)
    for rang, fichier in enumerate(fichiers, 1):
        nom = titre(fichier)
        contenu = CONVERTISSEURS[fichier.suffix.lower()](fichier)
        cible = SORTIE / f"{rang:02d}_{slug(nom)}.md"
        cible.write_text(f"# {nom}\n\n> Source : `{fichier.name}` — conversion fidèle "
                         f"(`scripts/convertir_documents_ao.py`), non reformulée.\n\n{contenu.strip()}\n", encoding="utf-8")
        print(f"{cible.relative_to(RACINE)} ({len(contenu):,} car.)")


if __name__ == "__main__":
    main()
