#!/usr/bin/env python3
"""Calcule les ratios de contraste WCAG 2.x des jetons des maquettes et échoue si l'un manque son seuil.

Usage : python3 docs/maquettes/outils/contrastes.py [--ecrire]
- sans option : affiche les tableaux Markdown ;
- --ecrire : remplace le bloc délimité de docs/maquettes/README.md (§2.3) par ces tableaux.
"""
import pathlib
import re
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
from palette import CLAIR, PAIRES, SOMBRE  # noqa: E402


def luminance(couleur: str) -> float:
    """Luminance relative (WCAG 2.x, sRGB)."""
    canaux = [int(couleur[i:i + 2], 16) / 255 for i in (1, 3, 5)]
    lineaires = [c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4 for c in canaux]
    return 0.2126 * lineaires[0] + 0.7152 * lineaires[1] + 0.0722 * lineaires[2]


def ratio(avant: str, arriere: str) -> float:
    claire, foncee = sorted((luminance(avant), luminance(arriere)), reverse=True)
    return (claire + 0.05) / (foncee + 0.05)


def tableau(nom: str, theme: dict) -> tuple[str, list[str]]:
    lignes = [f"| Paire ({nom}) | Avant-plan | Arrière-plan | Ratio | Seuil | Usage |", "|---|---|---|---:|---:|---|"]
    echecs = []
    for avant, arriere, seuil, usage in PAIRES:
        valeur = ratio(theme[avant], theme[arriere])
        # Troncature (et non arrondi) : un 4,499 ne doit jamais s'afficher 4,50.
        affiche = f"{int(valeur * 100) / 100:.2f}".replace(".", ",")
        lignes.append(f"| `{avant}` / `{arriere}` | `{theme[avant]}` | `{theme[arriere]}` | {affiche}:1 | "
                      f"{str(seuil).replace('.', ',')} | {usage} |")
        if valeur < seuil:
            echecs.append(f"{nom} : {avant}/{arriere} = {valeur:.2f} < {seuil}")
    return "\n".join(lignes), echecs


LISEZMOI = pathlib.Path(__file__).resolve().parent.parent / "README.md"
DEBUT, FIN = "<!-- debut-contrastes", "<!-- fin-contrastes -->"


def main() -> int:
    echecs, blocs = [], []
    for nom, theme in (("thème clair", CLAIR), ("thème sombre", SOMBRE)):
        texte, manques = tableau(nom, theme)
        blocs.append(texte)
        echecs += manques
    sortie = "\n\n".join(blocs)
    print(sortie)
    if "--ecrire" in sys.argv:
        contenu = LISEZMOI.read_text(encoding="utf-8")
        motif = re.compile(re.escape(DEBUT) + r"(.*?-->)\n.*?" + re.escape(FIN), re.S)
        contenu = motif.sub(lambda m: DEBUT + m.group(1) + "\n" + sortie + "\n" + FIN, contenu, count=1)
        LISEZMOI.write_text(contenu, encoding="utf-8")
    for echec in echecs:
        print("ÉCHEC", echec, file=sys.stderr)
    return 1 if echecs else 0


if __name__ == "__main__":
    sys.exit(main())
