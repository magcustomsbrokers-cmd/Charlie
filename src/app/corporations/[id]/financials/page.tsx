import { prisma } from "@/lib/prisma";
import { createFinancialStatement } from "@/lib/actions";
import { formatDatePH, formatPhp } from "@/lib/compliance";
import { Badge, Button, Card, EmptyState, Field, inputCls, tdCls, thCls } from "@/components/ui";

export const dynamic = "force-dynamic";

const php = (n: number | null) => (n === null ? "—" : formatPhp(n));

export default async function FinancialsPage({
  params,
}: PageProps<"/corporations/[id]/financials">) {
  const { id } = await params;
  const statements = await prisma.financialStatement.findMany({
    where: { corporationId: id },
    orderBy: { fiscalYear: "desc" },
  });
  const addFs = createFinancialStatement.bind(null, id);

  return (
    <div className="grid gap-6 lg:grid-cols-3">
      <div className="lg:col-span-2">
        <Card title="Financial statements on file">
          {statements.length === 0 ? (
            <EmptyState>
              No financial statements recorded. Track each fiscal year&apos;s AFS here to monitor
              SEC filing status (AFS due with the SEC based on the last digit of the SEC
              registration number; GIS due within 30 days of the annual meeting).
            </EmptyState>
          ) : (
            <table className="w-full">
              <thead>
                <tr>
                  <th className={thCls}>FY</th>
                  <th className={thCls}>Period end</th>
                  <th className={thCls}>Type</th>
                  <th className={thCls}>Assets</th>
                  <th className={thCls}>Liabilities</th>
                  <th className={thCls}>Equity</th>
                  <th className={thCls}>Revenue</th>
                  <th className={thCls}>Net income</th>
                  <th className={thCls}>SEC filing</th>
                </tr>
              </thead>
              <tbody>
                {statements.map((f) => (
                  <tr key={f.id} className="border-t border-slate-100">
                    <td className={tdCls}>{f.fiscalYear}</td>
                    <td className={tdCls}>{formatDatePH(f.periodEnd)}</td>
                    <td className={tdCls}>{f.type}</td>
                    <td className={tdCls}>{php(f.totalAssets)}</td>
                    <td className={tdCls}>{php(f.totalLiabilities)}</td>
                    <td className={tdCls}>{php(f.totalEquity)}</td>
                    <td className={tdCls}>{php(f.revenue)}</td>
                    <td className={tdCls}>{php(f.netIncome)}</td>
                    <td className={tdCls}>
                      <Badge ok={f.filedWithSec}>
                        {f.filedWithSec
                          ? `Filed${f.filedAt ? ` ${formatDatePH(f.filedAt)}` : ""}`
                          : "Not yet filed"}
                      </Badge>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </Card>
      </div>

      <Card title="Record financial statement">
        <form action={addFs} className="space-y-3">
          <div className="grid grid-cols-2 gap-2">
            <Field label="Fiscal year">
              <input name="fiscalYear" type="number" required className={inputCls} placeholder="2025" />
            </Field>
            <Field label="Period end">
              <input name="periodEnd" type="date" required className={inputCls} />
            </Field>
          </div>
          <Field label="Type">
            <select name="type" className={inputCls}>
              <option value="AUDITED">Audited (AFS)</option>
              <option value="INTERIM">Interim</option>
            </select>
          </Field>
          <div className="grid grid-cols-2 gap-2">
            <Field label="Total assets (₱)">
              <input name="totalAssets" type="number" step="0.01" className={inputCls} />
            </Field>
            <Field label="Total liabilities (₱)">
              <input name="totalLiabilities" type="number" step="0.01" className={inputCls} />
            </Field>
            <Field label="Total equity (₱)">
              <input name="totalEquity" type="number" step="0.01" className={inputCls} />
            </Field>
            <Field label="Revenue (₱)">
              <input name="revenue" type="number" step="0.01" className={inputCls} />
            </Field>
            <Field label="Net income (₱)">
              <input name="netIncome" type="number" step="0.01" className={inputCls} />
            </Field>
          </div>
          <label className="flex items-center gap-2 text-sm">
            <input type="checkbox" name="filedWithSec" /> Already filed with the SEC
          </label>
          <Field label="Notes">
            <input name="notes" className={inputCls} placeholder="Auditor, filing reference no., etc." />
          </Field>
          <Button>Record statement</Button>
        </form>
      </Card>
    </div>
  );
}
