# Charlie — AI Corporate Secretary for Philippine SEC Compliance

Charlie is a web application for corporate secretaries in the Philippines. It keeps a
corporation's corporate housekeeping records in one place and uses AI (Claude) to draft the
recurring documents required for SEC compliance under the Revised Corporation Code
(Republic Act No. 11232).

## Features

1. **Stock certificates** — generate certificates of stock (Sec. 62-compliant wording), with
   automatic entry in the stock & transfer book.
2. **Subscription agreements** — record subscriptions and auto-draft the subscription
   agreement (Secs. 59–69 references included).
3. **Stock & transfer book** — a running, dated register of issuances, transfers, and
   cancellations per corporation, with certificate status tracking.
4. **Notices — annual stockholders' meeting** — AI-drafted notice with default RA 11232
   agenda; deadline tracking (≥ 21 days' notice, Sec. 49).
5. **Notices — regular board meetings** — AI-drafted notice; deadline tracking (≥ 2 days'
   notice, Sec. 52).
6. **Notices — special board meetings** — same, for special meetings.
7. **Minutes — stockholders' meetings** — AI-drafted minutes seeded from the meeting's
   agenda, attendees, and your instructions; editable and versionable (draft/final).
8. **Minutes — board meetings** — same drafting flow for board meetings.
9. **Resolutions database + AI conflict check** — every adopted resolution is stored;
   paste any draft resolution and Charlie checks it against all prior board and
   stockholders' resolutions for conflicts or inconsistencies.
10. **Financial statements monitoring** — record each fiscal year's (audited or interim)
    financial statements and track SEC filing status.

Every generated document is archived in a searchable per-corporation document library.

## Stack

- [Next.js](https://nextjs.org) (App Router, TypeScript, Tailwind CSS, server actions)
- [Prisma](https://prisma.io) ORM with SQLite for development (swap `datasource` to
  PostgreSQL for production)
- [Anthropic Claude API](https://docs.claude.com) for document drafting and conflict
  analysis — with deterministic template fallbacks when no API key is configured

## Getting started

```bash
npm install
npx prisma db push          # create the SQLite database
npx tsx prisma/seed.ts      # optional: load a demo corporation
npm run dev                 # http://localhost:3000
```

### Enabling AI drafting

Copy `.env.example` to `.env` and set:

```
ANTHROPIC_API_KEY=sk-ant-...
# optional, defaults to claude-sonnet-5
ANTHROPIC_MODEL=claude-sonnet-5
```

Without a key the app still works: documents are generated from the built-in RA 11232
templates, and the conflict checker falls back to keyword screening.

## Legal notice periods encoded

| Meeting | Minimum written notice | Basis |
| --- | --- | --- |
| Annual stockholders' meeting | 21 days | Sec. 49, RA 11232 |
| Special stockholders' meeting | 1 week | Sec. 49, RA 11232 |
| Regular board meeting | 2 days | Sec. 52, RA 11232 |
| Special board meeting | 2 days | Sec. 52, RA 11232 |

Defaults apply unless the bylaws provide otherwise; the dashboard and each meeting page show
whether the notice deadline has been met.

## Disclaimer

Charlie produces **drafts for review by the corporate secretary and counsel**. It is not a
law firm and its output is not legal advice. Always verify generated documents against the
corporation's articles, bylaws, and current SEC issuances before use.
