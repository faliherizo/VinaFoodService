import { useState } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useInstallations } from "../../application/cas-utilisation/useInstallations";
import { useTypesInstallation } from "../../application/cas-utilisation/useTypesInstallation";
import type { Installation } from "../../domaine/modele/Installation";
import { TableauInstallations } from "../composant/TableauInstallations";
import { ModaleFermetureInstallation } from "../modale/ModaleFermetureInstallation";
import { ModaleNouvelleInstallation } from "../modale/ModaleNouvelleInstallation";
import { ModaleParametresOrganisation } from "../modale/ModaleParametresOrganisation";
import { ModaleUnites } from "../modale/ModaleUnites";

type Modale =
  | { readonly nature: "creation" }
  | { readonly nature: "parametres" }
  | { readonly nature: "unites"; readonly installation: Installation }
  | { readonly nature: "fermeture"; readonly installation: Installation };

interface ProprietesModale {
  readonly modale: Modale;
  readonly onFermer: () => void;
}

/** Une seule modale montée à la fois ; la démonter la ferme. */
function ModaleCourante({ modale, onFermer }: ProprietesModale) {
  switch (modale.nature) {
    case "creation":
      return <ModaleNouvelleInstallation onFermer={onFermer} />;
    case "parametres":
      return <ModaleParametresOrganisation onFermer={onFermer} />;
    case "unites":
      return <ModaleUnites installation={modale.installation} onFermer={onFermer} />;
    case "fermeture":
      return <ModaleFermetureInstallation installation={modale.installation} onFermer={onFermer} />;
  }
}

interface ProprietesListe {
  readonly onOuvrir: (modale: Modale) => void;
}

/** États de la liste : chargement, erreur annoncée, liste vide, installations. */
function ListeInstallations({ onOuvrir }: ProprietesListe) {
  const { t } = useTranslation();
  const installations = useInstallations();
  const types = useTypesInstallation();
  if (installations.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (installations.isError) return <AlerteErreur erreur={installations.error} />;
  if (installations.data.length === 0) return <p>{t("organisation.aucune")}</p>;
  return (
    <TableauInstallations installations={installations.data} types={types.data ?? []}
      onUnites={(installation) => onOuvrir({ nature: "unites", installation })}
      onFermer={(installation) => onOuvrir({ nature: "fermeture", installation })} />
  );
}

/** Console d'administration du tenant : installations et unités (MT-03). */
export function PageInstallations() {
  const { t } = useTranslation();
  const [modale, setModale] = useState<Modale | null>(null);
  return (
    <main>
      <h1>{t("organisation.titre")}</h1>
      <div className="actions">
        <button type="button" onClick={() => setModale({ nature: "creation" })}>{t("organisation.nouvelle")}</button>
        <button type="button" onClick={() => setModale({ nature: "parametres" })}>{t("organisation.parametres.ouvrir")}</button>
      </div>
      <ListeInstallations onOuvrir={setModale} />
      {modale !== null && <ModaleCourante modale={modale} onFermer={() => setModale(null)} />}
    </main>
  );
}
