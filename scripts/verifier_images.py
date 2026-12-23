#!/usr/bin/env python3
"""
Vérification des images avant un déploiement (VF-82, ADR 0200).

Lit `image_api` et `image_web` d'un ou plusieurs fichiers `*.tfvars`, refuse une image qui n'est pas désignée par empreinte, puis
exige pour chacune :
  1. la signature cosign sans clé émise par le gabarit de publication du dépôt, sur `main` ou `develop` ;
  2. l'attestation de la nomenclature CycloneDX, même identité ;
  3. l'attestation de provenance SLSA de GitHub, signée par le même gabarit.

    python3 scripts/verifier_images.py --depot <propriétaire>/<dépôt> infra/terraform/environnements/recette.tfvars

Code de sortie : 0 toutes vérifiées ; 1 au moins une vérification refusée ; 2 usage, fichier ou outil introuvable.
Outils requis : cosign (v2) et gh (sous-commande `attestation`). Bibliothèque standard seulement ; aucune commande passée à un
interpréteur de commandes.
"""
from __future__ import annotations

import argparse
import re
import shutil
import subprocess
import sys
from pathlib import Path
from typing import Callable, Sequence

EMETTEUR_OIDC = "https://token.actions.githubusercontent.com"
GABARIT_PUBLICATION = ".github/workflows/_gabarit-publication.yml"
BRANCHES_PUBLIEES = ("main", "develop")
VARIABLES_IMAGES = ("image_api", "image_web")

# Même motif que la validation Terraform (variables.tf) : registre et nom en minuscules, empreinte SHA-256 complète.
MOTIF_IMAGE = re.compile(r"^[a-z0-9][a-z0-9._/:-]*@sha256:[0-9a-f]{64}$")
MOTIF_DEPOT = re.compile(r"^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")
MOTIF_AFFECTATION = re.compile(r'^\s*(image_api|image_web)\s*=\s*"([^"]*)"\s*(?:#.*)?$')

Executeur = Callable[[Sequence[str]], int]


class ErreurUsage(Exception):
    """Fichier, dépôt ou image mal désignés : rien n'est vérifié."""


def lire_images(fichier: Path) -> dict[str, str]:
    """Rend {variable: image} pour image_api et image_web, toutes deux exigées."""
    if not fichier.is_file():
        raise ErreurUsage(f"{fichier} : fichier introuvable")
    images: dict[str, str] = {}
    for ligne in fichier.read_text(encoding="utf-8").splitlines():
        correspondance = MOTIF_AFFECTATION.match(ligne)
        if correspondance:
            images[correspondance.group(1)] = correspondance.group(2)
    manquantes = [v for v in VARIABLES_IMAGES if v not in images]
    if manquantes:
        raise ErreurUsage(f"{fichier} : {', '.join(manquantes)} absente(s)")
    for variable, image in images.items():
        if not MOTIF_IMAGE.match(image):
            raise ErreurUsage(
                f"{fichier} : {variable} = « {image} » n'est pas désignée par empreinte (…@sha256:<64 hexadécimaux>)"
            )
    return images


def identite_attendue(depot: str) -> str:
    """Expression de l'identité du certificat : le gabarit de publication du dépôt, sur une branche publiée seulement."""
    branches = "|".join(re.escape(b) for b in BRANCHES_PUBLIEES)
    return f"^https://github\\.com/{re.escape(depot)}/{re.escape(GABARIT_PUBLICATION)}@refs/heads/({branches})$"


def commandes(depot: str, image: str) -> list[tuple[str, list[str]]]:
    """Les trois vérifications d'une image, chacune nommée."""
    identite = ["--certificate-identity-regexp", identite_attendue(depot), "--certificate-oidc-issuer", EMETTEUR_OIDC]
    return [
        ("signature", ["cosign", "verify", *identite, image]),
        ("nomenclature CycloneDX", ["cosign", "verify-attestation", "--type", "cyclonedx", *identite, image]),
        ("provenance SLSA", ["gh", "attestation", "verify", f"oci://{image}", "--repo", depot,
                             "--signer-workflow", f"{depot}/{GABARIT_PUBLICATION}", "--bundle-from-oci"]),
    ]


def executer(commande: Sequence[str]) -> int:
    # Liste d'arguments, jamais de shell : l'image et le dépôt sont validés par motif avant d'arriver ici.
    return subprocess.run(list(commande), stdout=subprocess.DEVNULL, check=False).returncode


def verifier(depot: str, fichiers: Sequence[Path], executeur: Executeur = executer,
             trouver: Callable[[str], str | None] = shutil.which, sortie=sys.stdout) -> int:
    if not MOTIF_DEPOT.match(depot):
        raise ErreurUsage(f"dépôt « {depot} » : attendu <propriétaire>/<dépôt>")
    absents = [outil for outil in ("cosign", "gh") if trouver(outil) is None]
    if absents:
        raise ErreurUsage(f"outil(s) introuvable(s) : {', '.join(absents)}")
    images: list[str] = []
    for fichier in fichiers:
        for image in lire_images(fichier).values():
            if image not in images:
                images.append(image)
    refus = 0
    for image in images:
        for nom, commande in commandes(depot, image):
            code = executeur(commande)
            verdict = "vérifiée" if code == 0 else f"REFUSÉE (code {code})"
            print(f"{image} — {nom} : {verdict}", file=sortie)
            refus += code != 0
    print(f"{len(images)} image(s), {refus} vérification(s) refusée(s)", file=sortie)
    return 0 if refus == 0 else 1


def principal(arguments: Sequence[str] | None = None) -> int:
    analyseur = argparse.ArgumentParser(description="Vérifie la signature et les attestations des images d'un déploiement.")
    analyseur.add_argument("--depot", required=True, help="dépôt GitHub qui publie les images : <propriétaire>/<dépôt>")
    analyseur.add_argument("fichiers", nargs="+", type=Path, help="fichiers *.tfvars qui désignent image_api et image_web")
    options = analyseur.parse_args(arguments)
    try:
        return verifier(options.depot, options.fichiers)
    except ErreurUsage as erreur:
        print(f"erreur : {erreur}", file=sys.stderr)
        return 2


if __name__ == "__main__":
    sys.exit(principal())
