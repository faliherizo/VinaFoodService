import { useSearchParams } from "react-router";

/** Site des coûts porté dans l'adresse (`?site=`) : il passe du bottin à la fiche ; les autres paramètres sont gardés. */
export function useSiteCout(): readonly [string, (siteId: string) => void] {
  const [parametres, setParametres] = useSearchParams();
  const choisir = (siteId: string) => {
    setParametres((actuels) => {
      const suivants = new URLSearchParams(actuels);
      if (siteId === "") suivants.delete("site");
      else suivants.set("site", siteId);
      return suivants;
    }, { replace: true });
  };
  return [parametres.get("site") ?? "", choisir];
}
