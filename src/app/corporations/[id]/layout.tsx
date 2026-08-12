import Link from "next/link";
import { notFound } from "next/navigation";
import { prisma } from "@/lib/prisma";

export default async function CorporationLayout({
  children,
  params,
}: LayoutProps<"/corporations/[id]">) {
  const { id } = await params;
  const corp = await prisma.corporation.findUnique({ where: { id } });
  if (!corp) notFound();

  const tabs = [
    { href: `/corporations/${id}`, label: "Overview" },
    { href: `/corporations/${id}/stockholders`, label: "Stockholders" },
    { href: `/corporations/${id}/stock-book`, label: "Stock & Transfer Book" },
    { href: `/corporations/${id}/meetings`, label: "Meetings" },
    { href: `/corporations/${id}/financials`, label: "Financial Statements" },
    { href: `/corporations/${id}/documents`, label: "Documents" },
  ];

  return (
    <div>
      <div className="mb-4 print:hidden">
        <h1 className="text-xl font-semibold">{corp.name}</h1>
        <p className="text-xs text-slate-500">
          {corp.secRegistrationNo ? `SEC Reg. No. ${corp.secRegistrationNo}` : "SEC Reg. No. —"}
          {corp.principalOffice ? ` · ${corp.principalOffice}` : ""}
        </p>
        <nav className="mt-3 flex flex-wrap gap-1 border-b border-slate-200">
          {tabs.map((t) => (
            <Link
              key={t.href}
              href={t.href}
              className="rounded-t-md px-3 py-1.5 text-sm text-slate-600 hover:bg-slate-100 hover:text-slate-900"
            >
              {t.label}
            </Link>
          ))}
        </nav>
      </div>
      {children}
    </div>
  );
}
