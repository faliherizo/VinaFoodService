"""
Essais de la vérification des images avant un déploiement (VF-82, ADR 0200). cosign et gh sont simulés : aucune commande réelle.

    python3 -m unittest discover -s scripts/tests
"""
import contextlib
import io
import re
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent.parent))

import verifier_images as verificateur  # noqa: E402

EMPREINTE = "sha256:" + "0123456789abcdef" * 4
API = f"ghcr.io/editeur/vinafood-api@{EMPREINTE}"
WEB = f"ghcr.io/editeur/vinafood-web@{EMPREINTE}"
DEPOT = "editeur/VinaFoodService"


def tfvars(dossier: Path, contenu: str, nom: str = "recette.tfvars") -> Path:
    fichier = dossier / nom
    fichier.write_text(contenu, encoding="utf-8")
    return fichier


def outils_presents(_outil):
    return "/usr/local/bin/outil"


class EssaisVerifierImages(unittest.TestCase):

    def setUp(self):
        self._temp = tempfile.TemporaryDirectory()
        self.dossier = Path(self._temp.name)

    def tearDown(self):
        self._temp.cleanup()

    def test_lit_les_deux_images_designees_par_empreinte(self):
        # Arrange
        fichier = tfvars(self.dossier, f'organisme = "demo"\nimage_api      = "{API}"\nimage_web = "{WEB}" # commentaire\n')
        # Act
        images = verificateur.lire_images(fichier)
        # Assert
        self.assertEqual({"image_api": API, "image_web": WEB}, images)

    def test_refuse_une_image_designee_par_etiquette(self):
        # Arrange
        fichier = tfvars(self.dossier, f'image_api = "ghcr.io/editeur/vinafood-api:main"\nimage_web = "{WEB}"\n')
        # Act & Assert
        with self.assertRaisesRegex(verificateur.ErreurUsage, "image_api .* n'est pas désignée par empreinte"):
            verificateur.lire_images(fichier)

    def test_refuse_l_empreinte_a_remplacer_des_gabarits(self):
        # Arrange
        fichier = tfvars(self.dossier, 'image_api = "ghcr.io/x/vinafood-api@sha256:a-remplacer"\n'
                                       'image_web = "ghcr.io/x/vinafood-web@sha256:a-remplacer"\n')
        # Act & Assert
        with self.assertRaises(verificateur.ErreurUsage):
            verificateur.lire_images(fichier)

    def test_refuse_un_fichier_sans_image_du_client_web(self):
        # Arrange
        fichier = tfvars(self.dossier, f'image_api = "{API}"\n')
        # Act & Assert
        with self.assertRaisesRegex(verificateur.ErreurUsage, "image_web absente"):
            verificateur.lire_images(fichier)

    def test_refuse_un_fichier_introuvable(self):
        # Arrange
        absent = self.dossier / "absent.tfvars"
        # Act & Assert
        with self.assertRaisesRegex(verificateur.ErreurUsage, "fichier introuvable"):
            verificateur.lire_images(absent)

    def test_l_identite_attendue_admet_le_gabarit_du_depot_sur_main_ou_develop(self):
        base = f"https://github.com/{DEPOT}/.github/workflows/_gabarit-publication.yml@refs/heads/"
        for identite in (base + "main", base + "develop"):
            with self.subTest(identite=identite):
                # Arrange
                motif = re.compile(verificateur.identite_attendue(DEPOT))
                # Act
                admise = motif.match(identite)
                # Assert
                self.assertIsNotNone(admise)

    def test_l_identite_attendue_refuse_branche_flux_depot_ou_suffixe_etrangers(self):
        base = f"https://github.com/{DEPOT}/.github/workflows/"
        for identite in (
            base + "_gabarit-publication.yml@refs/heads/feature/VF-82",
            base + "devsecops.yml@refs/heads/main",
            "https://github.com/autre/VinaFoodService/.github/workflows/_gabarit-publication.yml@refs/heads/main",
            base + "_gabarit-publication.yml@refs/heads/main.evil",
            base + "_gabarit-publicationXyml@refs/heads/main",
        ):
            with self.subTest(identite=identite):
                # Arrange
                motif = re.compile(verificateur.identite_attendue(DEPOT))
                # Act
                admise = motif.match(identite)
                # Assert
                self.assertIsNone(admise)

    def test_executer_rend_le_code_de_sortie_de_la_commande(self):
        # Arrange
        commande = [sys.executable, "-c", "raise SystemExit(3)"]
        # Act
        code = verificateur.executer(commande)
        # Assert
        self.assertEqual(3, code)

    def test_exige_signature_nomenclature_et_provenance_par_image_sans_doublon(self):
        # Arrange
        recette = tfvars(self.dossier, f'image_api = "{API}"\nimage_web = "{WEB}"\n')
        releve = tfvars(self.dossier, f'image_api = "{API}"\nimage_web = "{WEB}"\n', "releve.tfvars")
        appels = []
        sortie = io.StringIO()
        # Act
        code = verificateur.verifier(DEPOT, [recette, releve], lambda c: appels.append(list(c)) or 0, outils_presents, sortie)
        # Assert
        self.assertEqual(0, code)
        self.assertEqual(6, len(appels))
        self.assertEqual(["cosign", "verify"], appels[0][:2])
        self.assertEqual(API, appels[0][-1])
        self.assertIn("--certificate-oidc-issuer", appels[0])
        self.assertIn(verificateur.EMETTEUR_OIDC, appels[0])
        self.assertEqual(["cosign", "verify-attestation", "--type", "cyclonedx"], appels[1][:4])
        self.assertEqual(["gh", "attestation", "verify", f"oci://{API}", "--repo", DEPOT], appels[2][:6])
        self.assertIn(f"{DEPOT}/.github/workflows/_gabarit-publication.yml", appels[2])
        self.assertEqual(WEB, appels[3][-1])
        self.assertIn("2 image(s), 0 vérification(s) refusée(s)", sortie.getvalue())

    def test_echoue_si_une_seule_verification_est_refusee(self):
        # Arrange
        fichier = tfvars(self.dossier, f'image_api = "{API}"\nimage_web = "{WEB}"\n')
        sortie = io.StringIO()

        def executeur(commande):
            return 1 if commande[:2] == ["cosign", "verify-attestation"] and commande[-1] == WEB else 0

        # Act
        code = verificateur.verifier(DEPOT, [fichier], executeur, outils_presents, sortie)
        # Assert
        self.assertEqual(1, code)
        self.assertIn(f"{WEB} — nomenclature CycloneDX : REFUSÉE (code 1)", sortie.getvalue())
        self.assertIn("1 vérification(s) refusée(s)", sortie.getvalue())

    def test_refuse_un_depot_mal_forme_sans_rien_executer(self):
        # Arrange
        fichier = tfvars(self.dossier, f'image_api = "{API}"\nimage_web = "{WEB}"\n')
        appels = []
        # Act & Assert
        with self.assertRaisesRegex(verificateur.ErreurUsage, "attendu <propriétaire>/<dépôt>"):
            verificateur.verifier("editeur/depot; rm -rf /", [fichier], appels.append, outils_presents, io.StringIO())
        self.assertEqual([], appels)

    def test_refuse_de_commencer_sans_cosign_ni_gh(self):
        # Arrange
        fichier = tfvars(self.dossier, f'image_api = "{API}"\nimage_web = "{WEB}"\n')
        # Act & Assert
        with self.assertRaisesRegex(verificateur.ErreurUsage, "introuvable.*cosign, gh"):
            verificateur.verifier(DEPOT, [fichier], lambda c: 0, lambda _o: None, io.StringIO())

    def test_principal_rend_2_sur_une_erreur_d_usage(self):
        # Arrange
        fichier = tfvars(self.dossier, 'image_api = "ghcr.io/x/api:1"\nimage_web = "ghcr.io/x/web:1"\n')
        erreurs = io.StringIO()
        # Act
        with contextlib.redirect_stderr(erreurs):
            code = verificateur.principal(["--depot", DEPOT, str(fichier)])
        # Assert
        self.assertEqual(2, code)
        self.assertIn("erreur :", erreurs.getvalue())


if __name__ == "__main__":
    unittest.main()
