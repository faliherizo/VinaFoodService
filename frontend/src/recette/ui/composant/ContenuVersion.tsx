import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useVersion } from "../../application/cas-utilisation/useRecette";
import { AUCUNE_SUBSTITUTION, type Recette, type References, type Substitutions, type VersionRecette } from "../../domaine/modele/Recette";
import { choisirComposante } from "../../domaine/regle/substitutions";
import { dateDeLInstant } from "../../domaine/regle/versions";
import { CarteAllergenes, CarteRendement, CarteService } from "./CartesRecette";
import { CarteCout, CoutLot } from "./CarteCout";
import { CarteNutrition } from "./CarteNutrition";
import { CartePhotos, type CommandesPhotos } from "./CartePhotos";
import { HistoriqueVersions } from "./HistoriqueVersions";
import { MiseALEchelle } from "./MiseALEchelle";
import { Preparation } from "./Preparation";
import { TableauIngredients, type ChoixComposantes } from "./TableauIngredients";

interface Proprietes {
  readonly recette: Recette;
  readonly references: References;
  readonly numero: number;
  /** Commandes de l'album, selon le droit recette.ecrire ; `null` : lecture seule. */
  readonly commandesPhotos: CommandesPhotos | null;
  /** Ouvre la désignation de l'unité « gramme » (recette.approuver) ; `null` : sans commande. */
  readonly onDesignerUniteMasse: (() => void) | null;
  /** `cout.lire` : carte du coût et coût du lot (VF-88) ; sans elle, rien n'est demandé au coût. */
  readonly peutLireCouts: boolean;
}

/** Version remplacée (CA-4) : lecture seule, annoncée par un bandeau écrit qui mène à la version active. */
function BandeauRemplacee({ recette, version }: { readonly recette: Recette; readonly version: VersionRecette }) {
  const { t } = useTranslation();
  return (
    <div className="bandeau-version" role="note">
      <p>{t("recette.fiche.remplacee", { numero: version.numero, date: dateDeLInstant(version.remplaceeLe ?? version.creeeLe) })}</p>
      {recette.versionActive !== null && (
        <Link to={`/planification/recettes/${encodeURIComponent(recette.id)}`}>{t("recette.fiche.voirActive")}</Link>
      )}
    </div>
  );
}

/**
 * Contenu d'une version (CA-12 à CA-14) : mise à l'échelle, ingrédients et préparation ; à droite, photographies (VF-04b), allergènes
 * calculés, valeur nutritive (VF-05b), portion et service, rendement et historique. Sous 1 200 px, une colonne où photographies et allergènes passent avant les
 * ingrédients. Les composantes choisies d'un gabarit (EF-02) relisent la version : quantités, allergènes et
 * valeur nutritive suivent la variante, comme le coût de revient et le coût du lot pour qui détient `cout.lire` (VF-88).
 */
export function ContenuVersion({ recette, references, numero, commandesPhotos, onDesignerUniteMasse, peutLireCouts }: Proprietes) {
  const { t } = useTranslation();
  const [portions, setPortions] = useState<number | null>(null);
  const [substitutions, setSubstitutions] = useState<Substitutions>(AUCUNE_SUBSTITUTION);
  const version = useVersion(recette.id, numero, portions, substitutions);
  const choix: ChoixComposantes = { substitutions, onRevenir: () => { setSubstitutions(AUCUNE_SUBSTITUTION); },
    onSubstituer: (rang, denreeId) => { setSubstitutions(choisirComposante(version.data, substitutions, rang, denreeId)); } };
  if (version.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (version.isError) return <AlerteErreur erreur={version.error} />;
  const contenu = version.data;
  const cout = { recetteId: recette.id, numero, demande: { portions, substitutions } };
  return (
    <>
      {contenu.etat === "REMPLACEE" && <BandeauRemplacee recette={recette} version={contenu} />}
      <div className="colonnes-recette">
        <div className="colonne-principale">
          <MiseALEchelle version={contenu} estRecalculee={portions !== null && !version.isPlaceholderData} onAppliquer={setPortions}
            coutLot={peutLireCouts && <CoutLot {...cout} />} />
          <TableauIngredients version={contenu} references={references} choix={choix} />
          <Preparation version={contenu} references={references} />
        </div>
        <div className="colonne-laterale">
          <CartePhotos recetteId={recette.id} commandes={commandesPhotos} />
          <CarteAllergenes version={contenu} references={references} />
          <CarteNutrition recetteId={recette.id} numero={numero} substitutions={substitutions} onDesigner={onDesignerUniteMasse} />
          {peutLireCouts && <CarteCout {...cout} estGabarit={contenu.estGabarit} />}
          <CarteService version={contenu} references={references} />
          <CarteRendement version={contenu} />
          <HistoriqueVersions recette={recette} numero={numero} />
        </div>
      </div>
    </>
  );
}
