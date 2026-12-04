import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useContingents, useSites } from "../../application/cas-utilisation/useContingents";
import type { Contingent } from "../../domaine/modele/Contingent";
import { TableauContingents } from "../composant/TableauContingents";
import { ModaleNouveauContingent } from "../modale/ModaleNouveauContingent";
import { ModaleNouvelleCedule } from "../modale/ModaleNouvelleCedule";

type Modale = { readonly nature: "creation" } | { readonly nature: "cedule"; readonly contingent: Contingent };

interface Proprietes {
  /** `prevision.ecrire` : création d'un contingent et ajout d'une cédule proposés (le serveur refuse de toute façon). */
  readonly peutEcrire: boolean;
}

interface ProprietesListe {
  readonly onCedule: ((contingent: Contingent) => void) | undefined;
}

/** États de la liste : chargement, erreur annoncée, liste vide, contingents. */
function ListeContingents({ onCedule }: ProprietesListe) {
  const { t } = useTranslation();
  const contingents = useContingents();
  const sites = useSites();
  if (contingents.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (contingents.isError) return <AlerteErreur erreur={contingents.error} />;
  if (contingents.data.length === 0) return <p>{t("prevision.aucun")}</p>;
  return <TableauContingents contingents={contingents.data} sites={sites.data ?? []} onAjouterCedule={onCedule} />;
}

function ModaleCourante({ modale, onFermer }: { readonly modale: Modale; readonly onFermer: () => void }) {
  const sites = useSites().data ?? [];
  if (modale.nature === "creation") return <ModaleNouveauContingent onFermer={onFermer} />;
  return <ModaleNouvelleCedule contingent={modale.contingent} sites={sites} onFermer={onFermer} />;
}

/** Contingents de travailleurs et leurs cédules par site (VF-07a, EF-17). */
export function PageContingents({ peutEcrire }: Proprietes) {
  const { t } = useTranslation();
  const [modale, setModale] = useState<Modale | null>(null);
  return (
    <main>
      <h1>{t("prevision.titre")}</h1>
      <p>{t("prevision.explication")}</p>
      {peutEcrire && (
        <div className="actions">
          <button type="button" onClick={() => setModale({ nature: "creation" })}>{t("prevision.nouveau")}</button>
        </div>
      )}
      <ListeContingents onCedule={peutEcrire ? (contingent) => setModale({ nature: "cedule", contingent }) : undefined} />
      {modale !== null && <ModaleCourante modale={modale} onFermer={() => setModale(null)} />}
    </main>
  );
}
