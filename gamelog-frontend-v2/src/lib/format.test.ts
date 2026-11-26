import { describe, expect, it } from "vitest";
import { igdbCover, timeAgo } from "./format";

describe("timeAgo", () => {
  const now = Date.parse("2026-11-26T12:00:00Z");

  it.each([
    ["2026-11-26T11:59:30Z", "just now"],
    ["2026-11-26T09:00:00Z", "3 hours ago"],
    ["2026-11-25T12:00:00Z", "yesterday"],
    ["2026-11-19T11:50:56+01:00", "last week"],
    ["2026-08-26T12:00:00Z", "3 months ago"],
  ])("formats %s as %s", (iso, expected) => {
    expect(timeAgo(iso, now)).toBe(expected);
  });
});

describe("igdbCover", () => {
  it("switches any IGDB image size to the retina cover size", () => {
    expect(igdbCover("https://images.igdb.com/igdb/image/upload/t_1080p/cocv1v.jpg")).toBe(
      "https://images.igdb.com/igdb/image/upload/t_cover_big_2x/cocv1v.jpg",
    );
  });
});
