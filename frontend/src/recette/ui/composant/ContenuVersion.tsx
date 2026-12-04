import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useVersion } from "../../application/cas-utilisation/useRecette";
import type { Recette, References, VersionRecette } from "../../domaine/modele/Recette";
import { dateDeLInstant } from "../../domaine/regle/versions";
import { CarteAllergenes, CarteRendement, CarteService } from "./CartesRecette";
import { HistoriqueVersions } from "./HistoriqueVersions";
import { MiseALEchelle } from "./MiseALEchelle";
import { Preparation } from "./Preparation";
import { TableauIngredients } from "./TableauIngredients";

interface Proprietes {
  readonly recette: Recette;
  readonly references: References;
  readonly numero: number;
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
 * Contenu d'une version (CA-12 à CA-14) : mise à l'échelle, ingrédients et préparation ; à droite, allergènes calculés, portion et
 * service, rendement et historique. Sous 1 200 px, une colonne où les allergènes passent avant les ingrédients.
 */
export function ContenuVersion({ recette, references, numero }: Proprietes) {
  const { t } = useTranslation();
  const [portions, setPortions] = useState<number | null>(null);
  const version = useVersion(recette.id, numero, portions);
  if (version.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (version.isError) return <AlerteErreur erreur={version.error} />;
  const contenu = version.data;
  return (
    <>
      {contenu.etat === "REMPLACEE" && <BandeauRemplacee recette={recette} version={contenu} />}
      <div className="colonnes-recette">
        <div className="colonne-principale">
          <MiseALEchelle version={contenu} estRecalculee={portions !== null && !version.isPlaceholderData} onAppliquer={setPortions} />
          <TableauIngredients version={contenu} references={references} />
          <Preparation version={contenu} references={references} />
        </div>
        <div className="colonne-laterale">
          <CarteAllergenes version={contenu} references={references} />
          <CarteService version={contenu} references={references} />
          <CarteRendement version={contenu} />
          <HistoriqueVersions recette={recette} numero={numero} />
        </div>
      </div>
    </>
  );
}
