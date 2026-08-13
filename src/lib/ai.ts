import Anthropic from "@anthropic-ai/sdk";

const MODEL = process.env.ANTHROPIC_MODEL ?? "claude-sonnet-5";

export function aiAvailable(): boolean {
  return Boolean(process.env.ANTHROPIC_API_KEY);
}

function client(): Anthropic {
  return new Anthropic({ apiKey: process.env.ANTHROPIC_API_KEY });
}

const SYSTEM_PROMPT = `You are an expert Philippine corporate secretarial assistant. You draft documents for SEC corporate compliance under the Revised Corporation Code of the Philippines (RA 11232): stock certificates, subscription agreements, meeting notices, and minutes of stockholders' and board of directors' meetings.

Rules:
- Use formal Philippine legal drafting style and correct RA 11232 citations.
- Never invent facts (names, amounts, dates, registration numbers) that are not in the provided context; keep bracketed placeholders like [time] for anything unknown.
- Return ONLY the document text, no commentary or markdown fences.`;

/**
 * Ask Claude to improve/complete a template-generated draft using extra
 * context or instructions. Falls back to the template when no API key is set.
 */
export async function refineDraft(args: {
  kind: string;
  template: string;
  instructions?: string;
}): Promise<{ content: string; usedAi: boolean }> {
  if (!aiAvailable()) return { content: args.template, usedAi: false };
  try {
    const res = await client().messages.create({
      model: MODEL,
      max_tokens: 4000,
      system: SYSTEM_PROMPT,
      messages: [
        {
          role: "user",
          content: `Document type: ${args.kind}

Below is a draft generated from the corporation's records. Review and improve it: fix awkward phrasing, ensure RA 11232 compliance, and apply the additional instructions if any. Keep all factual details exactly as given.

${args.instructions ? `Additional instructions: ${args.instructions}\n\n` : ""}--- DRAFT ---
${args.template}
--- END DRAFT ---`,
        },
      ],
    });
    const text = res.content
      .filter((b): b is Anthropic.TextBlock => b.type === "text")
      .map((b) => b.text)
      .join("\n")
      .trim();
    return text ? { content: text, usedAi: true } : { content: args.template, usedAi: false };
  } catch {
    return { content: args.template, usedAi: false };
  }
}

export interface PriorResolution {
  number: string;
  title: string;
  body: string;
  meetingDate: string;
  meetingType: string;
}

/**
 * Check a draft resolution/minutes text against prior board and stockholder
 * resolutions for conflicts or inconsistencies. Uses Claude when available;
 * otherwise falls back to keyword-overlap flagging.
 */
export async function checkConflicts(args: {
  draft: string;
  prior: PriorResolution[];
}): Promise<{ analysis: string; usedAi: boolean }> {
  if (args.prior.length === 0) {
    return { analysis: "No prior resolutions on record — nothing to check against.", usedAi: false };
  }

  if (aiAvailable()) {
    try {
      const res = await client().messages.create({
        model: MODEL,
        max_tokens: 2000,
        system:
          "You are an expert Philippine corporate secretarial assistant. You review draft resolutions and minutes against a corporation's prior resolutions to flag conflicts, inconsistencies, overlaps, or matters requiring amendment or repeal of earlier resolutions. Be specific: cite resolution numbers. If there is no conflict, say so plainly.",
        messages: [
          {
            role: "user",
            content: `PRIOR RESOLUTIONS ON RECORD:
${args.prior
  .map(
    (r) => `[${r.number}] ${r.title} (${r.meetingType}, ${r.meetingDate})
${r.body}`
  )
  .join("\n\n")}

DRAFT UNDER REVIEW:
${args.draft}

List any conflicts or inconsistencies with the prior resolutions, citing resolution numbers, and recommend how to resolve them (e.g., expressly repeal or amend the earlier resolution). If none, state that no conflicts were found.`,
          },
        ],
      });
      const text = res.content
        .filter((b): b is Anthropic.TextBlock => b.type === "text")
        .map((b) => b.text)
        .join("\n")
        .trim();
      if (text) return { analysis: text, usedAi: true };
    } catch {
      // fall through to keyword check
    }
  }

  // Fallback: naive keyword-overlap flagging.
  const stop = new Set(
    "the a an and or of to in for by with on at is are be that this shall resolved whereas corporation board directors stockholders meeting".split(" ")
  );
  const words = (s: string) =>
    new Set(
      s
        .toLowerCase()
        .replace(/[^a-z0-9\s]/g, " ")
        .split(/\s+/)
        .filter((w) => w.length > 3 && !stop.has(w))
    );
  const draftWords = words(args.draft);
  const flagged = args.prior
    .map((r) => {
      const overlap = [...words(`${r.title} ${r.body}`)].filter((w) => draftWords.has(w));
      return { r, score: overlap.length, overlap };
    })
    .filter((x) => x.score >= 5)
    .sort((a, b) => b.score - a.score)
    .slice(0, 5);

  if (!flagged.length) {
    return {
      analysis:
        "Keyword screening found no prior resolutions with significant subject-matter overlap. (Set ANTHROPIC_API_KEY for full AI conflict analysis.)",
      usedAi: false,
    };
  }
  return {
    analysis:
      "Keyword screening flagged the following prior resolutions as covering similar subject matter — review them for possible conflict before adoption (set ANTHROPIC_API_KEY for full AI analysis):\n\n" +
      flagged
        .map(
          (x) =>
            `• [${x.r.number}] ${x.r.title} (${x.r.meetingType}, ${x.r.meetingDate}) — shared terms: ${x.overlap.slice(0, 8).join(", ")}`
        )
        .join("\n"),
    usedAi: false,
  };
}
