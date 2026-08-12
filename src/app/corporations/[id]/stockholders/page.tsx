import Link from "next/link";
import { prisma } from "@/lib/prisma";
import { createStockholder, createSubscription } from "@/lib/actions";
import { formatPhp } from "@/lib/compliance";
import { Button, Card, EmptyState, Field, inputCls, tdCls, thCls } from "@/components/ui";

export const dynamic = "force-dynamic";

export default async function StockholdersPage({
  params,
}: PageProps<"/corporations/[id]/stockholders">) {
  const { id } = await params;
  const [stockholders, stockClasses] = await Promise.all([
    prisma.stockholder.findMany({
      where: { corporationId: id },
      include: { subscriptions: { include: { stockClass: true, document: true } } },
      orderBy: { name: "asc" },
    }),
    prisma.stockClass.findMany({ where: { corporationId: id } }),
  ]);
  const addStockholder = createStockholder.bind(null, id);
  const addSubscription = createSubscription.bind(null, id);

  return (
    <div className="grid gap-6 lg:grid-cols-3">
      <div className="lg:col-span-2 space-y-6">
        <Card title="Stockholders & subscriptions">
          {stockholders.length === 0 ? (
            <EmptyState>No stockholders yet.</EmptyState>
          ) : (
            <table className="w-full">
              <thead>
                <tr>
                  <th className={thCls}>Name</th>
                  <th className={thCls}>Nationality</th>
                  <th className={thCls}>Subscriptions</th>
                </tr>
              </thead>
              <tbody>
                {stockholders.map((s) => (
                  <tr key={s.id} className="border-t border-slate-100 align-top">
                    <td className={tdCls}>
                      {s.name}
                      {s.email && <div className="text-xs text-slate-400">{s.email}</div>}
                    </td>
                    <td className={tdCls}>{s.nationality ?? "—"}</td>
                    <td className={tdCls}>
                      {s.subscriptions.length === 0 ? (
                        <span className="text-slate-400">None</span>
                      ) : (
                        <ul className="space-y-1">
                          {s.subscriptions.map((sub) => (
                            <li key={sub.id} className="text-sm">
                              {sub.sharesSubscribed.toLocaleString()} {sub.stockClass.name} @{" "}
                              {formatPhp(sub.pricePerShare)} — paid {formatPhp(sub.amountPaid)}
                              {sub.document && (
                                <>
                                  {" · "}
                                  <Link
                                    href={`/corporations/${id}/documents/${sub.document.id}`}
                                    className="text-blue-700 hover:underline"
                                  >
                                    agreement
                                  </Link>
                                </>
                              )}
                            </li>
                          ))}
                        </ul>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </Card>

        <Card title="New subscription (drafts the subscription agreement)">
          <form action={addSubscription} className="grid gap-2 sm:grid-cols-2">
            <Field label="Subscriber">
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
                    {sc.name} (par {formatPhp(sc.parValue)})
                  </option>
                ))}
              </select>
            </Field>
            <Field label="Shares subscribed">
              <input name="shares" type="number" min="1" required className={inputCls} />
            </Field>
            <Field label="Price per share (₱)">
              <input name="pricePerShare" type="number" step="0.01" required className={inputCls} />
            </Field>
            <Field label="Amount paid (₱)">
              <input name="amountPaid" type="number" step="0.01" defaultValue="0" className={inputCls} />
            </Field>
            <div className="flex items-end">
              <Button>Record & draft agreement</Button>
            </div>
          </form>
        </Card>
      </div>

      <Card title="New stockholder">
        <form action={addStockholder} className="space-y-3">
          <Field label="Full name">
            <input name="name" required className={inputCls} />
          </Field>
          <Field label="Address">
            <input name="address" className={inputCls} />
          </Field>
          <Field label="Nationality">
            <input name="nationality" defaultValue="Filipino" className={inputCls} />
          </Field>
          <Field label="TIN">
            <input name="tin" className={inputCls} />
          </Field>
          <Field label="Email">
            <input name="email" type="email" className={inputCls} />
          </Field>
          <Button>Add stockholder</Button>
        </form>
      </Card>
    </div>
  );
}
