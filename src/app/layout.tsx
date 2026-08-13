import type { Metadata } from "next";
import Link from "next/link";
import "./globals.css";

export const metadata: Metadata = {
  title: "Charlie — AI Corporate Secretary (Philippines)",
  description:
    "AI-assisted SEC corporate compliance for Philippine corporate secretaries: stock certificates, subscription agreements, stock & transfer book, meeting notices, and minutes.",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="en" className="h-full antialiased">
      <body className="min-h-full flex flex-col bg-slate-50 text-slate-900">
        <header className="bg-slate-900 text-white print:hidden">
          <div className="mx-auto max-w-6xl px-4 py-3 flex items-center gap-3">
            <Link href="/" className="text-lg font-semibold tracking-tight">
              Charlie
            </Link>
            <span className="text-xs text-slate-300">
              AI Corporate Secretary · Philippine SEC Compliance
            </span>
          </div>
        </header>
        <main className="mx-auto w-full max-w-6xl flex-1 px-4 py-6">{children}</main>
        <footer className="border-t border-slate-200 py-4 text-center text-xs text-slate-400 print:hidden">
          Charlie generates drafts for review by the corporate secretary and counsel — it is
          not a substitute for legal advice.
        </footer>
      </body>
    </html>
  );
}
