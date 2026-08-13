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
- [Prisma](https://prisma.io) ORM with PostgreSQL
- [Anthropic Claude API](https://docs.claude.com) for document drafting and conflict
  analysis — with deterministic template fallbacks when no API key is configured

## Getting started (local development)

Requires Node.js 20+ and a PostgreSQL database (a free [Neon](https://neon.tech) database
works fine for development too — just paste its connection string).

```bash
npm install
cp .env.example .env        # then set DATABASE_URL to your Postgres connection string
npx prisma db push          # create the tables
npx tsx prisma/seed.ts      # optional: load a demo corporation
npm run dev                 # http://localhost:3000
```

## Deploying to Vercel (beta testing URL)

The repository is deploy-ready: `npm run build` runs `prisma generate`, syncs the schema
to the database (`prisma db push`), and builds the app, so a plain Vercel deployment works
with no extra configuration.

1. **Database** — create a free PostgreSQL database on [Neon](https://neon.tech) (or use
   Vercel's Marketplace → Neon integration, which does steps 1 and 3 together). Copy the
   connection string.
2. **Import the repo** — at [vercel.com/new](https://vercel.com/new), sign in with GitHub
   and import this repository. Framework preset: Next.js (auto-detected). Select the
   branch you want to deploy.
3. **Environment variables** — in the project settings, add:
   - `DATABASE_URL` — the Neon connection string (required)
   - `ANTHROPIC_API_KEY` — from [console.anthropic.com](https://console.anthropic.com)
     (optional but recommended; enables AI drafting)
4. **Deploy** — Vercel builds and gives you a public URL like
   `https://charlie-<your-team>.vercel.app`. Share it with your beta testers.

> ⚠️ **Before real client data goes in:** the app has no authentication yet — anyone with
> the URL can view and edit all records. Keep the beta URL private, or add a login layer
> (e.g. Vercel's deployment protection, or an auth library like Auth.js/Clerk) first.

To load the demo corporation into the production database, run the seed locally with the
production `DATABASE_URL` in your `.env`: `npx tsx prisma/seed.ts`.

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
