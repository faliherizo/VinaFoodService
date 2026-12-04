import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useRemplacerParametres } from "../../application/cas-utilisation/useTarification";
import type { ParametresTarification } from "../../domaine/modele/Tarification";
import { AlerteEcriture } from "../composant/AlerteEcriture";

interface Proprietes {
  readonly parametres: ParametresTarification;
  readonly onFermer: () => void;
}

/** Seuil de variation du tenant (VF-03, CA-8) : au-delà, une ligne chargée reste en quarantaine ; remplacé sur la version lue. */
export function ModaleSeuil({ parametres, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const remplacement = useRemplacerParametres();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    remplacement.mutate({ version: parametres.version, saisie: valeurDuChamp(donnees, "seuilVariation") }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("tarification.seuil.titre")} onFermer={onFermer}>
      {remplacement.isError && <AlerteEcriture erreur={remplacement.error} onRechargee={remplacement.reset} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("tarification.seuil.champ")} aide={t("tarification.seuil.aide")} nom="seuilVariation" type="number"
          valeurInitiale={String(parametres.seuilVariation)} erreur={remplacement.error} />
        <button type="submit" disabled={remplacement.isPending}>{t("tarification.seuil.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
