import { describe, expect, it } from "vitest";
import { codeSaisi } from "./codeVerification";

describe("codeSaisi", () => {
  it("retire les espaces d'un code collé et garde le reste tel quel", () => {
    // Act
    const codes = [codeSaisi(" 123 456\t"), codeSaisi("abcd-efgh")];

    // Assert
    expect(codes).toEqual(["123456", "abcd-efgh"]);
  });
});
