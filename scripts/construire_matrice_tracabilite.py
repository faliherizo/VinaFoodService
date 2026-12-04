#!/usr/bin/env python3
"""
Matrice de traçabilité AM011681 : exigence (EF, ENF) → origine dans l'appel → priorité → stories qui la servent.

    python3 scripts/construire_matrice_tracabilite.py

Lit 02_exigences/01_exigences_fonctionnelles.md, 02_exigences/02_exigences_non_fonctionnelles.md et docs/stories/README.md ;
écrit 02_exigences/05_matrice_tracabilite.md. Une exigence sans story est signalée : c'est un trou de la feuille de route.
"""
import re
from pathlib import Path

RACINE = Path(__file__).resolve().parent.parent
EXIGENCES = RACINE / "docs" / "AM011681_Dossier_Analyse" / "02_exigences"
STORIES = RACINE / "docs" / "stories" / "README.md"


def lignes_tableau(fichier: Path, prefixe: str):
    for ligne in fichier.read_text(encoding="utf-8").splitlines():
        cellules = [c.strip() for c in ligne.strip().strip("|").split("|")]
        if cellules and re.fullmatch(rf"{prefixe}-\d+", cellules[0]):
            yield cellules


def plages(texte: str, prefixe: str):
    """« EF-01, 03-07 » → {EF-01, EF-03, …, EF-07} ; un nombre nu hérite du dernier préfixe vu."""
    trouves, courant = set(), None
    for jeton in re.findall(r"(?:([A-Z]+)-)?(\d+)(?:-(\d+))?", texte):
        nom, debut, fin = jeton
        courant = nom or courant
        if courant != prefixe:
            continue
        for n in range(int(debut), int(fin or debut) + 1):
            trouves.add(f"{prefixe}-{n:02d}")
    return trouves


def stories():
    for ligne in STORIES.read_text(encoding="utf-8").splitlines():
        cellules = [c.strip() for c in ligne.strip().strip("|").split("|")]
        # Une story se cite seule (« VF-01 ») ou liée à sa fiche (« [VF-01](VF-01.md) »).
        story = re.fullmatch(r"\[?(VF-\w+)\]?(?:\([^)]*\))?", cellules[0]) if cellules else None
        if story:
            yield story.group(1), cellules[2], cellules[5]


def main():
    carnet = list(stories())
    sortie = ["# Matrice de traçabilité", "",
              "> Générée par `scripts/construire_matrice_tracabilite.py` — ne pas modifier à la main.", ""]
    manquantes = []
    for prefixe, fichier, titre in (("EF", "01_exigences_fonctionnelles.md", "Exigences fonctionnelles"),
                                    ("ENF", "02_exigences_non_fonctionnelles.md", "Exigences non fonctionnelles")):
        sortie += [f"## {titre}", "", "| Exigence | Origine | Priorité | Stories | Lot |", "|---|---|---|---|---|"]
        for cellules in lignes_tableau(EXIGENCES / fichier, prefixe):
            ident, origine = cellules[0], cellules[1]
            priorite = cellules[2] if prefixe == "EF" else "—"
            servies = [(s, lot) for s, exig, lot in carnet if ident in plages(exig, prefixe)]
            if not servies:
                manquantes.append(ident)
            sortie.append(f"| {ident} | {origine} | {priorite} | {', '.join(s for s, _ in servies) or '**aucune**'} | "
                          f"{', '.join(sorted({l for _, l in servies})) or '—'} |")
        sortie.append("")
    sortie += ["## Exigences sans story", "", ", ".join(manquantes) if manquantes else "Aucune.", ""]
    (EXIGENCES / "05_matrice_tracabilite.md").write_text("\n".join(sortie), encoding="utf-8")
    print(f"Matrice écrite ; sans story : {', '.join(manquantes) or 'aucune'}")


if __name__ == "__main__":
    main()
