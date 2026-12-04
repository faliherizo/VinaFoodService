import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useNavigate, useParams, useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useRecette, useReferences } from "../../application/cas-utilisation/useRecette";
import { AUCUNE_REFERENCE, type Recette, type References } from "../../domaine/modele/Recette";
import { numeroAffiche, type Droits } from "../../domaine/regle/versions";
import { CommandesRecette } from "../composant/CommandesRecette";
import { ContenuVersion } from "../composant/ContenuVersion";
import { EnteteRecette } from "../composant/EnteteRecette";
import { ModaleActivation } from "../modale/ModaleActivation";
import { ModaleModificationFiche } from "../modale/ModaleModificationFiche";

interface ProprietesFiche {
  readonly recette: Recette;
  readonly references: References;
  readonly numero: number;
  readonly droits: Droits;
}

/** Fiche d'une version : en-tête, commandes (sauf sur une version remplacée, en lecture seule), modales et contenu. */
function Fiche({ recette, references, numero, droits }: ProprietesFiche) {
  const naviguer = useNavigate();
  const [modale, setModale] = useState<"fiche" | "activation" | null>(null);
  const fermer = () => { setModale(null); };
  const activee = () => { setModale(null); void naviguer(`/planification/recettes/${encodeURIComponent(recette.id)}`); };
  const estRemplacee = recette.versions.some((version) => version.numero === numero && version.etat === "REMPLACEE");
  return (
    <>
      <EnteteRecette recette={recette} references={references} numero={numero} />
      {!estRemplacee && <CommandesRecette recette={recette} droits={droits} onActiver={() => { setModale("activation"); }}
        onModifierFiche={() => { setModale("fiche"); }} />}
      <ContenuVersion key={numero} recette={recette} references={references} numero={numero} />
      {modale === "fiche" && <ModaleModificationFiche recette={recette} references={references} onFermer={fermer} />}
      {modale === "activation" && recette.versionBrouillon !== null && (
        <ModaleActivation recette={recette} brouillon={recette.versionBrouillon} onActivee={activee} onFermer={fermer} />
      )}
    </>
  );
}

/**
 * Fiche recette (VF-04, CA-12 à CA-14, CA-17 ; EF-01, EF-03 à EF-06) : `?version=n` ouvre une version ; sinon l'active, sinon le
 * brouillon. Les commandes suivent les permissions (le serveur refuse de toute façon).
 */
export function PageFicheRecette(droits: Droits) {
  const { t } = useTranslation();
  const id = String(useParams()["id"]);
  const [parametres] = useSearchParams();
  const recette = useRecette(id);
  const references = useReferences().data ?? AUCUNE_REFERENCE;
  const numero = recette.isSuccess ? numeroAffiche(recette.data, parametres.get("version")) : null;
  return (
    <main className="fiche-recette">
      <p><Link to="/planification/recettes">{t("recette.retour")}</Link></p>
      {recette.isPending && <p role="status">{t("commun.chargement")}</p>}
      {recette.isError && <AlerteErreur erreur={recette.error} />}
      {recette.isSuccess && numero === null && <p>{t("recette.fiche.aucuneVersion")}</p>}
      {recette.isSuccess && numero !== null && (
        <Fiche recette={recette.data} references={references} numero={numero} droits={droits} />
      )}
    </main>
  );
}
