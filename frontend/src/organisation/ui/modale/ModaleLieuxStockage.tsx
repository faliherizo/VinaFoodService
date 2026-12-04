import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useLieuxStockage } from "../../application/cas-utilisation/useLieuxStockage";
import { useOuvrirLieuStockage } from "../../application/cas-utilisation/useOuvrirLieuStockage";
import { useTypesLieux } from "../../application/cas-utilisation/useTypesStructure";
import { peutEtreFermee, type Installation, type TypeStructure } from "../../domaine/modele/Installation";
import { normaliserCode } from "../../domaine/regle/normaliserCode";

interface Proprietes {
  readonly installation: Installation;
  readonly onFermer: () => void;
}

/** Lieux du site, chacun avec son type traduit (ou « Sans type ») ; états de chargement, d'erreur et de liste vide. */
function ListeLieux({ installation, types }: { readonly installation: string; readonly types: readonly TypeStructure[] }) {
  const { t, i18n } = useTranslation();
  const lieux = useLieuxStockage(installation);
  const libelleType = (typeId: string | null) => {
    const type = types.find((candidat) => candidat.id === typeId);
    return type === undefined ? t("organisation.lieux.sansType") : libelleTraduit(type.libelles, i18n.language, type.code);
  };
  if (lieux.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (lieux.isError) return <AlerteErreur erreur={lieux.error} />;
  if (lieux.data.length === 0) return <p>{t("organisation.lieux.aucun")}</p>;
  return (
    <ul aria-label={t("organisation.lieux.liste")}>
      {lieux.data.map((lieu) => (
        <li key={lieu.id}>{t("organisation.lieux.element", { code: lieu.code, nom: lieu.nom, type: libelleType(lieu.typeId) })}</li>
      ))}
    </ul>
  );
}

/** Lieux de stockage d'un site, avec leur type, et ouverture d'un lieu (VF-01a, CA-3) ; aucune ouverture dans un site fermé. */
export function ModaleLieuxStockage({ installation, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const ouverture = useOuvrirLieuStockage(installation.id);
  const types = useTypesLieux().data ?? [];
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = evenement.currentTarget;
    const donnees = new FormData(formulaire);
    ouverture.mutate({ code: normaliserCode(valeurDuChamp(donnees, "code")), nom: valeurDuChamp(donnees, "nom"),
      typeId: valeurDuChamp(donnees, "typeId") }, { onSuccess: () => formulaire.reset() });
  };
  return (
    <ModaleDialogue titre={t("organisation.lieux.titre", { code: installation.code })} onFermer={onFermer}>
      <ListeLieux installation={installation.id} types={types} />
      {peutEtreFermee(installation) ? (
        <form onSubmit={soumettre} noValidate>
          {ouverture.isError && <AlerteErreur erreur={ouverture.error} />}
          <ChampFormulaire libelle={t("organisation.champ.code")} aide={t("organisation.champ.aideCode")} nom="code" erreur={ouverture.error} />
          <ChampFormulaire libelle={t("organisation.champ.nom")} nom="nom" erreur={ouverture.error} />
          <ChampSelection libelle={t("organisation.lieux.type")} nom="typeId" optionVide={t("organisation.lieux.sansType")}
            options={types.filter((type) => type.estEnVigueur)
              .map((type) => ({ valeur: type.id, libelle: libelleTraduit(type.libelles, i18n.language, type.code) }))}
            erreur={ouverture.error} />
          <button type="submit" disabled={ouverture.isPending}>{t("organisation.lieux.ajouter")}</button>
        </form>
      ) : (
        <p>{t("organisation.lieux.fermee")}</p>
      )}
    </ModaleDialogue>
  );
}
