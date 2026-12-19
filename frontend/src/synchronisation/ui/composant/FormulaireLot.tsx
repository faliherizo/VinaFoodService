import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { useSaisirRegistre } from "../../application/cas-utilisation/useSynchronisation";
import type { DenreeLotPaquet, LieuPaquet } from "../../domaine/modele/Synchronisation";
import { lireQuantite, texteFacultatif } from "../../domaine/regle/registres";
import { choisi } from "../../domaine/regle/synchronisation";
import { ChampChoix, ChampSaisie, PiedFormulaire } from "./ChampsHorsLigne";

const VIERGE = { quantite: "", peremption: "", numero: "" };

function InscriptionLot({ denrees, premiere, lieux }: { readonly denrees: readonly DenreeLotPaquet[];
  readonly premiere: DenreeLotPaquet; readonly lieux: readonly LieuPaquet[] }) {
  const { t } = useTranslation();
  const saisir = useSaisirRegistre();
  const [saisie, setSaisie] = useState({ denreeId: premiere.denreeId, lieuId: "", ...VIERGE });
  const [erreur, setErreur] = useState<string | null>(null);
  const soumettre = (evenement: SyntheticEvent) => {
    evenement.preventDefault();
    const quantite = lireQuantite(saisie.quantite, true);
    setErreur(quantite.estValide ? null : "synchronisation.saisie.quantiteRequise");
    if (!quantite.estValide || quantite.valeur === null) return;
    const denree = choisi(denrees, (candidate) => candidate.denreeId === saisie.denreeId);
    saisir.mutate({ designation: t("synchronisation.registres.designationLot", { denree: denree.nom }), saisie: {
      type: "INSCRIPTION_LOT", lot: { denreeId: denree.denreeId, quantite: quantite.valeur, uniteId: denree.uniteId,
        peremption: texteFacultatif(saisie.peremption), numero: texteFacultatif(saisie.numero), lieuId: texteFacultatif(saisie.lieuId) } } },
    { onSuccess: () => { setSaisie({ ...saisie, ...VIERGE }); } });
  };
  return (
    <form aria-labelledby="titre-lot" onSubmit={soumettre} noValidate>
      <h3 id="titre-lot">{t("synchronisation.registres.titreLot")}</h3>
      <ChampChoix libelle={t("synchronisation.saisie.denree")} valeur={saisie.denreeId}
        onChanger={(denreeId) => { setSaisie({ ...saisie, denreeId }); }}>
        {denrees.map((denree) => <option key={denree.denreeId} value={denree.denreeId}>{denree.nom}</option>)}
      </ChampChoix>
      <ChampSaisie libelle={t("synchronisation.registres.quantiteLot")} valeur={saisie.quantite}
        aide={t("synchronisation.saisie.unitePrincipale")} onChanger={(quantite) => { setSaisie({ ...saisie, quantite }); }} />
      <ChampSaisie libelle={t("synchronisation.registres.peremption")} type="date" valeur={saisie.peremption}
        onChanger={(peremption) => { setSaisie({ ...saisie, peremption }); }} />
      <ChampSaisie libelle={t("synchronisation.registres.numeroLot")} type="text" valeur={saisie.numero}
        onChanger={(numero) => { setSaisie({ ...saisie, numero }); }} />
      <ChampChoix libelle={t("synchronisation.registres.lieu")} valeur={saisie.lieuId}
        onChanger={(lieuId) => { setSaisie({ ...saisie, lieuId }); }}>
        <option value="">{t("synchronisation.registres.aucunLieu")}</option>
        {lieux.map((lieu) => <option key={lieu.id} value={lieu.id}>{lieu.nom}</option>)}
      </ChampChoix>
      <PiedFormulaire erreur={erreur === null ? null : t(erreur)} libelle={t("synchronisation.registres.enregistrerLot")}
        estBloque={saisir.isPending} />
    </form>
  );
}

/** Lot reçu inscrit hors ligne (VF-40 ; EF-38) : quantité dans l'unité principale, péremption, numéro, lieu. */
export function FormulaireLot({ denrees, lieux }: { readonly denrees: readonly DenreeLotPaquet[] | null;
  readonly lieux: readonly LieuPaquet[] }) {
  const { t } = useTranslation();
  if (denrees === null) return null;
  const [premiere] = denrees;
  if (premiere === undefined) return <p>{t("synchronisation.registres.aucuneDenree")}</p>;
  return <InscriptionLot denrees={denrees} premiere={premiere} lieux={lieux} />;
}
