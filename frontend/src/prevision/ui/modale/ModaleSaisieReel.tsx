import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useSaisirPresence } from "../../application/cas-utilisation/usePrevisionPresences";
import type { TypePrevision } from "../../domaine/modele/Prevision";
import { ErreurSite } from "../composant/ErreurSite";

interface Proprietes {
  readonly siteId: string;
  readonly nomSite: string;
  readonly jour: string;
  readonly repas: readonly TypePrevision[];
  readonly onFermer: () => void;
}

/** Saisie du réel d'un repas (VF-16, CA-1) : une nouvelle saisie du même repas corrige la précédente. */
export function ModaleSaisieReel({ siteId, nomSite, jour, repas, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const saisie = useSaisirPresence();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    saisie.mutate({ siteId, jour: valeurDuChamp(donnees, "jour"), typeRepasId: valeurDuChamp(donnees, "typeRepasId"),
      nombre: valeurDuChamp(donnees, "nombre") }, { onSuccess: onFermer });
  };
  const options = repas.filter((type) => type.estEnVigueur)
    .map((type) => ({ valeur: type.id, libelle: libelleTraduit(type.libelles, i18n.language, type.code) }));
  return (
    <ModaleDialogue titre={t("previsions.saisie.titre", { site: nomSite })} onFermer={onFermer}>
      <p>{t("previsions.saisie.explication")}</p>
      {saisie.isError && <AlerteErreur erreur={saisie.error} />}
      <ErreurSite erreur={saisie.error} />
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("previsions.saisie.jour")} aide={t("previsions.saisie.aideJour")} nom="jour" type="date"
          valeurInitiale={jour} erreur={saisie.error} />
        <ChampSelection libelle={t("previsions.saisie.repas")} nom="typeRepasId" options={options}
          optionVide={t("previsions.saisie.choisirRepas")} erreur={saisie.error} />
        <ChampFormulaire libelle={t("previsions.saisie.nombre")} aide={t("previsions.saisie.aideNombre")} nom="nombre" type="number"
          erreur={saisie.error} />
        <button type="submit" disabled={saisie.isPending}>{t("previsions.saisie.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
