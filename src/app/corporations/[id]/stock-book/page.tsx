import Link from "next/link";
import { prisma } from "@/lib/prisma";
import { issueCertificate, recordTransfer } from "@/lib/actions";
import { formatDatePH, formatPhp } from "@/lib/compliance";
import { Badge, Button, Card, EmptyState, Field, inputCls, tdCls, thCls } from "@/components/ui";

export const dynamic = "force-dynamic";

export default async function StockBookPage({
  params,
}: PageProps<"/corporations/[id]/stock-book">) {
  const { id } = await params;
  const [entries, certificates, stockholders, stockClasses] = await Promise.all([
    prisma.transferBookEntry.findMany({
      where: { corporationId: id },
      include: { fromStockholder: true, toStockholder: true },
      orderBy: { entryDate: "desc" },
    }),
    prisma.stockCertificate.findMany({
      where: { stockClass: { corporationId: id } },
      include: { stockholder: true, stockClass: true, document: true },
      orderBy: { dateIssued: "desc" },
    }),
    prisma.stockholder.findMany({ where: { corporationId: id }, orderBy: { name: "asc" } }),
    prisma.stockClass.findMany({ where: { corporationId: id } }),
  ]);
  const issue = issueCertificate.bind(null, id);
  const transfer = recordTransfer.bind(null, id);
  const nextCertNo = String(certificates.length + 1).padStart(3, "0");

  return (
    <div className="space-y-6">
      <div className="grid gap-6 lg:grid-cols-2">
        <Card title="Issue stock certificate">
          <form action={issue} className="grid gap-2 sm:grid-cols-2">
            <Field label="Certificate no.">
              <input name="certificateNo" defaultValue={nextCertNo} required className={inputCls} />
            </Field>
            <Field label="Stockholder">
              <select name="stockholderId" required className={inputCls}>
                {stockholders.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.name}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Stock class">
              <select name="stockClassId" required className={inputCls}>
                {stockClasses.map((sc) => (
                  <option key={sc.id} value={sc.id}>
                    {sc.name}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Shares">
              <input name="shares" type="number" min="1" required className={inputCls} />
            </Field>
            <div className="col-span-full">
              <Button>Issue & generate certificate</Button>
              <p className="mt-1 text-xs text-slate-400">
                Sec. 62, RA 11232: issue only for fully paid subscriptions.
              </p>
            </div>
          </form>
        </Card>

        <Card title="Record transfer">
          <form action={transfer} className="grid gap-2 sm:grid-cols-2">
            <Field label="From (transferor)">
              <select name="fromStockholderId" required className={inputCls}>
                {stockholders.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.name}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="To (transferee)">
              <select name="toStockholderId" required className={inputCls}>
                {stockholders.map((s) => (
                  <option key={s.id} value={s.id}>
                    {s.name}
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Certificate no(s). surrendered">
              <input name="certificateNos" className={inputCls} placeholder="001, 002" />
            </Field>
            <Field label="Shares">
              <input name="shares" type="number" min="1" required className={inputCls} />
            </Field>
            <Field label="Consideration (₱)">
              <input name="considerationPhp" type="number" step="0.01" className={inputCls} />
            </Field>
            <Field label="Notes">
              <input name="notes" className={inputCls} placeholder="Deed of assignment dated…" />
            </Field>
            <div className="col-span-full">
              <Button>Record in stock & transfer book</Button>
            </div>
          </form>
        </Card>
      </div>

      <Card title="Stock certificates">
        {certificates.length === 0 ? (
          <EmptyState>No certificates issued yet.</EmptyState>
        ) : (
          <table className="w-full">
            <thead>
              <tr>
                <th className={thCls}>Cert. no.</th>
                <th className={thCls}>Stockholder</th>
                <th className={thCls}>Class</th>
                <th className={thCls}>Shares</th>
                <th className={thCls}>Issued</th>
                <th className={thCls}>Status</th>
                <th className={thCls}>Document</th>
              </tr>
            </thead>
            <tbody>
              {certificates.map((c) => (
                <tr key={c.id} className="border-t border-slate-100">
                  <td className={tdCls}>{c.certificateNo}</td>
                  <td className={tdCls}>{c.stockholder.name}</td>
                  <td className={tdCls}>{c.stockClass.name}</td>
                  <td className={tdCls}>{c.shares.toLocaleString()}</td>
                  <td className={tdCls}>{formatDatePH(c.dateIssued)}</td>
                  <td className={tdCls}>
                    <Badge ok={c.status === "ACTIVE"}>{c.status}</Badge>
                  </td>
                  <td className={tdCls}>
                    {c.document ? (
                      <Link
                        href={`/corporations/${id}/documents/${c.document.id}`}
                        className="text-blue-700 hover:underline"
                      >
                        view
                      </Link>
                    ) : (
                      "—"
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </Card>

      <Card title="Stock & transfer book">
        {entries.length === 0 ? (
          <EmptyState>No entries yet. Issuances and transfers are recorded here automatically.</EmptyState>
        ) : (
          <table className="w-full">
            <thead>
              <tr>
                <th className={thCls}>Date</th>
                <th className={thCls}>Type</th>
                <th className={thCls}>From</th>
                <th className={thCls}>To</th>
                <th className={thCls}>Cert. no(s).</th>
                <th className={thCls}>Shares</th>
                <th className={thCls}>Consideration</th>
                <th className={thCls}>Notes</th>
              </tr>
            </thead>
            <tbody>
              {entries.map((e) => (
                <tr key={e.id} className="border-t border-slate-100">
                  <td className={tdCls}>{formatDatePH(e.entryDate)}</td>
                  <td className={tdCls}>{e.type}</td>
                  <td className={tdCls}>{e.fromStockholder?.name ?? "—"}</td>
                  <td className={tdCls}>{e.toStockholder?.name ?? "—"}</td>
                  <td className={tdCls}>{e.certificateNos ?? "—"}</td>
                  <td className={tdCls}>{e.shares.toLocaleString()}</td>
                  <td className={tdCls}>{e.considerationPhp ? formatPhp(e.considerationPhp) : "—"}</td>
                  <td className={tdCls}>{e.notes ?? "—"}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </Card>
    </div>
  );
}
