import { useTranslation } from "react-i18next";
import { Link, useParams } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useRecette, useReferences, useVersion } from "../../application/cas-utilisation/useRecette";
import { AUCUNE_SUBSTITUTION, type Recette, type References } from "../../domaine/modele/Recette";
import { FormulaireBrouillon } from "../composant/FormulaireBrouillon";

interface ProprietesBrouillon {
  readonly recette: Recette;
  readonly numero: number;
  /** `undefined` tant que les références ne sont pas lues : les listes de choix du formulaire en dépendent dès son montage. */
  readonly references: References | undefined;
}

/** Brouillon lu tel quel (portions de base), puis son formulaire, monté une fois : un rechargement ne perd pas la saisie. */
function Brouillon({ recette, numero, references }: ProprietesBrouillon) {
  const { t } = useTranslation();
  const version = useVersion(recette.id, numero, null, AUCUNE_SUBSTITUTION);
  const estPret = version.isSuccess && references !== undefined;
  return (
    <>
      <h1>{t("recette.brouillon.titre", { nom: recette.nom, numero })}</h1>
      <p>{t("recette.brouillon.explication")}</p>
      {version.isPending && <p role="status">{t("commun.chargement")}</p>}
      {version.isError && <AlerteErreur erreur={version.error} />}
      {estPret && <FormulaireBrouillon key={numero} recette={recette} version={version.data} references={references} />}
    </>
  );
}

/** Brouillon de recette (VF-04, CA-7 à CA-10, CA-17 ; EF-03 à EF-06) : formulaire du contenu du brouillon ouvert. */
export function PageBrouillonRecette() {
  const { t } = useTranslation();
  const id = String(useParams()["id"]);
  const recette = useRecette(id);
  const references = useReferences().data;
  const brouillon = recette.data?.versionBrouillon ?? null;
  return (
    <main className="brouillon-recette">
      <p><Link to={`/planification/recettes/${encodeURIComponent(id)}`}>{t("recette.brouillon.retour")}</Link></p>
      {recette.isPending && <p role="status">{t("commun.chargement")}</p>}
      {recette.isError && <AlerteErreur erreur={recette.error} />}
      {recette.isSuccess && brouillon === null && (
        <>
          <h1>{recette.data.nom}</h1>
          <p>{t("recette.brouillon.aucun")}</p>
        </>
      )}
      {recette.isSuccess && brouillon !== null && <Brouillon recette={recette.data} numero={brouillon} references={references} />}
    </main>
  );
}
