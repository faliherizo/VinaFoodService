import { renderHook } from "@testing-library/react";
import { describe, expect, it } from "vitest";
import { useParametresSynchronisation } from "./useParametresSynchronisation";

describe("useParametresSynchronisation", () => {
  it("exige la passerelle des paramètres composée à la racine", () => {
    // Arrange
    const appel = () => renderHook(() => useParametresSynchronisation());

    // Act & Assert
    expect(appel).toThrow("ContexteParametresSynchronisation absent");
  });
});
