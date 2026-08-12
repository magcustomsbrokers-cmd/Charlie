import Link from "next/link";
import { prisma } from "@/lib/prisma";
import { formatDateTimePH } from "@/lib/compliance";
import { Card, EmptyState, tdCls, thCls } from "@/components/ui";

export const dynamic = "force-dynamic";

const TYPE_LABELS: Record<string, string> = {
  STOCK_CERTIFICATE: "Stock Certificate",
  SUBSCRIPTION_AGREEMENT: "Subscription Agreement",
  NOTICE_ASM: "Notice — Stockholders' Meeting",
  NOTICE_REGULAR_BOARD: "Notice — Regular Board Meeting",
  NOTICE_SPECIAL_BOARD: "Notice — Special Board Meeting",
  MINUTES_STOCKHOLDERS: "Minutes — Stockholders' Meeting",
  MINUTES_BOARD: "Minutes — Board Meeting",
  OTHER: "Other",
};

export default async function DocumentsPage({
  params,
}: PageProps<"/corporations/[id]/documents">) {
  const { id } = await params;
  const documents = await prisma.document.findMany({
    where: { corporationId: id },
    orderBy: { createdAt: "desc" },
  });

  return (
    <Card title="Generated documents">
      {documents.length === 0 ? (
        <EmptyState>
          No documents yet. Documents generated across the app (certificates, agreements,
          notices, minutes) are archived here for retrieval.
        </EmptyState>
      ) : (
        <table className="w-full">
          <thead>
            <tr>
              <th className={thCls}>Title</th>
              <th className={thCls}>Type</th>
              <th className={thCls}>Created</th>
              <th className={thCls}>Source</th>
            </tr>
          </thead>
          <tbody>
            {documents.map((d) => (
              <tr key={d.id} className="border-t border-slate-100">
                <td className={tdCls}>
                  <Link
                    href={`/corporations/${id}/documents/${d.id}`}
                    className="text-blue-700 hover:underline"
                  >
                    {d.title}
                  </Link>
                </td>
                <td className={tdCls}>{TYPE_LABELS[d.type] ?? d.type}</td>
                <td className={tdCls}>{formatDateTimePH(d.createdAt)}</td>
                <td className={tdCls}>{d.generatedByAi ? "AI-drafted" : "Template"}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </Card>
  );
}
