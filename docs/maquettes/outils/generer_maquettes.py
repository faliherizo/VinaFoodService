#!/usr/bin/env python3
"""Génère les fils de fer SVG de docs/maquettes/svg à partir des écrans décrits dans ecrans_*.py.

Usage : python3 docs/maquettes/outils/generer_maquettes.py [--verifier]
- sans option : écrit chaque SVG, vérifie qu'il est bien formé et qu'aucun texte borné ne déborde de son conteneur ;
- --verifier : n'écrit rien, échoue si un SVG du dépôt diffère de ce que le générateur produit (maquette modifiée à la main).
"""
import pathlib
import sys
import xml.dom.minidom

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import ecrans_gestion  # noqa: E402
import ecrans_planification  # noqa: E402
import ecrans_terrain  # noqa: E402

SORTIE = pathlib.Path(__file__).resolve().parent.parent / "svg"


def main() -> int:
    verifier = "--verifier" in sys.argv
    toiles = [fabrique() for module in (ecrans_planification, ecrans_terrain, ecrans_gestion) for fabrique in module.ECRANS]
    noms = [toile.nom for toile in toiles]
    erreurs = [f"nom en double : {nom}" for nom in set(noms) if noms.count(nom) > 1]
    for toile in toiles:
        contenu = toile.svg()
        xml.dom.minidom.parseString(contenu.encode("utf-8"))
        erreurs += toile.debordements
        fichier = SORTIE / f"{toile.nom}.svg"
        if verifier:
            if not fichier.exists() or fichier.read_text(encoding="utf-8") != contenu:
                erreurs.append(f"{fichier.name} n'est pas à jour : relancer le générateur")
        else:
            fichier.write_text(contenu, encoding="utf-8")
    if not verifier:
        orphelins = sorted(f.name for f in SORTIE.glob("*.svg") if f.stem not in noms)
        erreurs += [f"SVG sans écran dans le générateur : {nom}" for nom in orphelins]
    for erreur in erreurs:
        print("ÉCHEC", erreur, file=sys.stderr)
    print(f"{len(toiles)} maquettes {'vérifiées' if verifier else 'générées'} dans {SORTIE}")
    return 1 if erreurs else 0


if __name__ == "__main__":
    sys.exit(main())
