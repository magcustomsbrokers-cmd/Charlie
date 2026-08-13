import Link from "next/link";
import { notFound } from "next/navigation";
import { prisma } from "@/lib/prisma";
import { formatDateTimePH } from "@/lib/compliance";

export const dynamic = "force-dynamic";

export default async function DocumentView({
  params,
}: PageProps<"/corporations/[id]/documents/[docId]">) {
  const { id, docId } = await params;
  const doc = await prisma.document.findUnique({ where: { id: docId } });
  if (!doc || doc.corporationId !== id) notFound();

  return (
    <div>
      <div className="mb-3 flex items-center justify-between print:hidden">
        <div>
          <h2 className="font-semibold">{doc.title}</h2>
          <p className="text-xs text-slate-500">
            {formatDateTimePH(doc.createdAt)} · {doc.generatedByAi ? "AI-drafted — review before use" : "Template-generated"}
          </p>
        </div>
        <Link
          href={`/corporations/${id}/documents`}
          className="text-sm text-blue-700 hover:underline"
        >
          ← All documents
        </Link>
      </div>
      <div className="rounded-lg border border-slate-200 bg-white p-8 shadow-sm print:border-0 print:p-0 print:shadow-none">
        <pre className="whitespace-pre-wrap font-serif text-sm leading-relaxed">{doc.content}</pre>
      </div>
    </div>
  );
}
