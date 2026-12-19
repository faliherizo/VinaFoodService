import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { useSaisirRegistre } from "../../application/cas-utilisation/useSynchronisation";
import type { CongelationPaquet, LieuPaquet, SurplusCongelablePaquet, SurplusCongelePaquet } from "../../domaine/modele/Synchronisation";
import { lireQuantite, texteFacultatif } from "../../domaine/regle/registres";
import { choisi } from "../../domaine/regle/synchronisation";
import { ChampChoix, ChampSaisie, PiedFormulaire } from "./ChampsHorsLigne";

interface ProprietesMise {
  readonly congelation: CongelationPaquet;
  readonly premier: SurplusCongelablePaquet;
  readonly lieux: readonly LieuPaquet[];
}

function MiseAuCongelateur({ congelation, premier, lieux }: ProprietesMise) {
  const { t } = useTranslation();
  const saisir = useSaisirRegistre();
  const [saisie, setSaisie] = useState({ surplusId: premier.surplusId, portions: "", dureeId: congelation.durees[0]?.id ?? "",
    lieuId: lieux[0]?.id ?? "" });
  const [erreur, setErreur] = useState<string | null>(null);
  const soumettre = (evenement: SyntheticEvent) => {
    evenement.preventDefault();
    const portions = lireQuantite(saisie.portions, true);
    setErreur(portions.estValide ? null : "synchronisation.saisie.quantiteRequise");
    if (!portions.estValide) return;
    const surplus = choisi(congelation.congelables, (candidat) => candidat.surplusId === saisie.surplusId);
    saisir.mutate({ designation: t("synchronisation.registres.designationCongelation", { mets: surplus.nomMets }), saisie: {
      type: "CONGELATION_SURPLUS", congelation: { surplusId: surplus.surplusId, portions: portions.valeur, congeleLe: null,
        dureeId: texteFacultatif(saisie.dureeId), lieuId: texteFacultatif(saisie.lieuId), precision: null } } },
    { onSuccess: () => { setSaisie({ ...saisie, portions: "" }); } });
  };
  return (
    <form aria-labelledby="titre-congelation" onSubmit={soumettre} noValidate>
      <h3 id="titre-congelation">{t("synchronisation.registres.titreCongelation")}</h3>
      <ChampChoix libelle={t("synchronisation.registres.surplus")} valeur={saisie.surplusId}
        onChanger={(surplusId) => { setSaisie({ ...saisie, surplusId }); }}>
        {congelation.congelables.map((surplus) => <option key={surplus.surplusId} value={surplus.surplusId}>
          {t("synchronisation.registres.surplusCongelable", { nom: surplus.nomMets, jour: surplus.jour, portions: surplus.portions })}</option>)}
      </ChampChoix>
      <ChampSaisie libelle={t("synchronisation.registres.portions")} valeur={saisie.portions}
        onChanger={(portions) => { setSaisie({ ...saisie, portions }); }} />
      <ChampChoix libelle={t("synchronisation.registres.duree")} valeur={saisie.dureeId}
        onChanger={(dureeId) => { setSaisie({ ...saisie, dureeId }); }}>
        {congelation.durees.map((duree) => <option key={duree.id} value={duree.id}>{duree.code}</option>)}
      </ChampChoix>
      <ChampChoix libelle={t("synchronisation.registres.lieu")} valeur={saisie.lieuId}
        onChanger={(lieuId) => { setSaisie({ ...saisie, lieuId }); }}>
        {lieux.map((lieu) => <option key={lieu.id} value={lieu.id}>{lieu.nom}</option>)}
      </ChampChoix>
      <PiedFormulaire erreur={erreur === null ? null : t(erreur)} libelle={t("synchronisation.registres.enregistrerCongelation")}
        estBloque={saisir.isPending} />
    </form>
  );
}

function SortieDuCongelateur({ congelation, premier }: { readonly congelation: CongelationPaquet;
  readonly premier: SurplusCongelePaquet }) {
  const { t } = useTranslation();
  const saisir = useSaisirRegistre();
  const [saisie, setSaisie] = useState({ congelationId: premier.congelationId, portions: "" });
  const [erreur, setErreur] = useState<string | null>(null);
  const soumettre = (evenement: SyntheticEvent) => {
    evenement.preventDefault();
    const portions = lireQuantite(saisie.portions, true);
    setErreur(portions.estValide ? null : "synchronisation.saisie.quantiteRequise");
    if (!portions.estValide) return;
    const congele = choisi(congelation.auCongelateur, (candidat) => candidat.congelationId === saisie.congelationId);
    saisir.mutate({ designation: t("synchronisation.registres.designationSortie", { mets: congele.nom }), saisie: {
      type: "SORTIE_CONGELATION", sortie: { congelationId: congele.congelationId, portions: portions.valeur } } },
    { onSuccess: () => { setSaisie({ ...saisie, portions: "" }); } });
  };
  return (
    <form aria-labelledby="titre-sortie" onSubmit={soumettre} noValidate>
      <h3 id="titre-sortie">{t("synchronisation.registres.titreSortie")}</h3>
      <ChampChoix libelle={t("synchronisation.registres.surplusCongele")} valeur={saisie.congelationId}
        onChanger={(congelationId) => { setSaisie({ ...saisie, congelationId }); }}>
        {congelation.auCongelateur.map((congele) => <option key={congele.congelationId} value={congele.congelationId}>
          {t("synchronisation.registres.surplusAuCongelateur", { nom: congele.nom, restantes: congele.restantes,
            lieu: congele.nomLieu ?? "—" })}</option>)}
      </ChampChoix>
      <ChampSaisie libelle={t("synchronisation.registres.portionsSorties")} valeur={saisie.portions}
        onChanger={(portions) => { setSaisie({ ...saisie, portions }); }} />
      <PiedFormulaire erreur={erreur === null ? null : t(erreur)} libelle={t("synchronisation.registres.enregistrerSortie")}
        estBloque={saisir.isPending} />
    </form>
  );
}

/**
 * Registre de congélation, hors ligne (VF-40 ; EF-38) : mise au congélateur d'un surplus, sortie de portions congelées. Absent si
 * la personne ne peut pas lire et tenir l'inventaire du site.
 */
export function FormulaireCongelation({ congelation, lieux }: { readonly congelation: CongelationPaquet | null;
  readonly lieux: readonly LieuPaquet[] }) {
  const { t } = useTranslation();
  if (congelation === null) return null;
  const [premierCongelable] = congelation.congelables;
  const [premierCongele] = congelation.auCongelateur;
  return (
    <>
      {premierCongelable === undefined ? <p>{t("synchronisation.registres.aucunSurplusCongelable")}</p>
        : <MiseAuCongelateur congelation={congelation} premier={premierCongelable} lieux={lieux} />}
      {premierCongele === undefined ? <p>{t("synchronisation.registres.aucunSurplusCongele")}</p>
        : <SortieDuCongelateur congelation={congelation} premier={premierCongele} />}
    </>
  );
}
