import { useState } from "react";
import { useTranslation } from "react-i18next";
import { Link, useNavigate, useParams, useSearchParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useRecette, useReferences } from "../../application/cas-utilisation/useRecette";
import type { Photo } from "../../domaine/modele/Photo";
import { AUCUNE_REFERENCE, type Recette, type References } from "../../domaine/modele/Recette";
import { numeroAffiche, type Droits } from "../../domaine/regle/versions";
import type { CommandesPhotos } from "../composant/CartePhotos";
import { CommandesRecette } from "../composant/CommandesRecette";
import { ContenuVersion } from "../composant/ContenuVersion";
import { EnteteRecette } from "../composant/EnteteRecette";
import { ModaleActivation } from "../modale/ModaleActivation";
import { ModaleAjoutPhoto } from "../modale/ModaleAjoutPhoto";
import { ModaleModificationFiche } from "../modale/ModaleModificationFiche";
import { ModaleRetraitPhoto } from "../modale/ModaleRetraitPhoto";
import { ModaleTextePhoto } from "../modale/ModaleTextePhoto";
import { ModaleUniteMasse } from "../modale/ModaleUniteMasse";

/** Modale de l'album ouverte depuis la carte des photographies. */
type ModalePhoto = { readonly nature: "ajout" } | { readonly nature: "texte" | "retrait"; readonly photo: Photo };

/** Modales de l'album (VF-04b) : ajout, texte de remplacement, retrait confirmé. */
function ModalesPhotos({ recetteId, modale, onFermer }: { readonly recetteId: string; readonly modale: ModalePhoto;
  readonly onFermer: () => void }) {
  if (modale.nature === "ajout") return <ModaleAjoutPhoto recetteId={recetteId} onFermer={onFermer} />;
  if (modale.nature === "texte") return <ModaleTextePhoto recetteId={recetteId} photo={modale.photo} onFermer={onFermer} />;
  return <ModaleRetraitPhoto recetteId={recetteId} photo={modale.photo} onFermer={onFermer} />;
}

/** Commandes de l'album pour qui détient recette.ecrire ; sinon `null` (lecture seule). */
function commandesAlbum(peutEcrire: boolean, ouvrir: (modale: ModalePhoto) => void): CommandesPhotos | null {
  if (!peutEcrire) return null;
  return { onAjouter: () => { ouvrir({ nature: "ajout" }); }, onModifierTexte: (photo) => { ouvrir({ nature: "texte", photo }); },
    onRetirer: (photo) => { ouvrir({ nature: "retrait", photo }); } };
}

/** Droits de la fiche : ceux de la recette, et `cout.lire` pour le coût de revient (VF-88). */
export interface DroitsFiche extends Droits {
  readonly peutLireCouts: boolean;
}

interface ProprietesFiche {
  readonly recette: Recette;
  readonly references: References;
  readonly numero: number;
  readonly droits: DroitsFiche;
}

/** Fiche d'une version : en-tête, commandes (sauf sur une version remplacée, en lecture seule), modales et contenu. */
function Fiche({ recette, references, numero, droits }: ProprietesFiche) {
  const naviguer = useNavigate();
  const [modale, setModale] = useState<"fiche" | "activation" | "uniteMasse" | null>(null);
  const [modalePhoto, setModalePhoto] = useState<ModalePhoto | null>(null);
  const commandesPhotos = commandesAlbum(droits.peutEcrire, setModalePhoto);
  const fermer = () => { setModale(null); };
  const activee = () => { setModale(null); void naviguer(`/planification/recettes/${encodeURIComponent(recette.id)}`); };
  const estRemplacee = recette.versions.some((version) => version.numero === numero && version.etat === "REMPLACEE");
  return (
    <>
      <EnteteRecette recette={recette} references={references} numero={numero} />
      {!estRemplacee && <CommandesRecette recette={recette} droits={droits} onActiver={() => { setModale("activation"); }}
        onModifierFiche={() => { setModale("fiche"); }} />}
      <ContenuVersion key={numero} recette={recette} references={references} numero={numero} commandesPhotos={commandesPhotos}
        onDesignerUniteMasse={droits.peutApprouver ? () => { setModale("uniteMasse"); } : null}
        peutLireCouts={droits.peutLireCouts} />
      {modalePhoto !== null && <ModalesPhotos recetteId={recette.id} modale={modalePhoto} onFermer={() => { setModalePhoto(null); }} />}
      {modale === "uniteMasse" && <ModaleUniteMasse references={references} onFermer={fermer} />}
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
export function PageFicheRecette(droits: DroitsFiche) {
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
