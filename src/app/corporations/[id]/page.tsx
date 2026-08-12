import { prisma } from "@/lib/prisma";
import { createOfficer } from "@/lib/actions";
import { formatPhp } from "@/lib/compliance";
import { Button, Card, EmptyState, Field, inputCls, tdCls, thCls } from "@/components/ui";

export const dynamic = "force-dynamic";

export default async function CorporationOverview({
  params,
}: PageProps<"/corporations/[id]">) {
  const { id } = await params;
  const corp = await prisma.corporation.findUniqueOrThrow({
    where: { id },
    include: {
      stockClasses: { include: { certificates: { where: { status: "ACTIVE" } }, subscriptions: true } },
      officers: { orderBy: { position: "asc" } },
    },
  });
  const createOfficerForCorp = createOfficer.bind(null, id);

  return (
    <div className="grid gap-6 lg:grid-cols-2">
      <Card title="Capital structure">
        <table className="w-full">
          <thead>
            <tr>
              <th className={thCls}>Class</th>
              <th className={thCls}>Par value</th>
              <th className={thCls}>Authorized</th>
              <th className={thCls}>Subscribed</th>
              <th className={thCls}>Issued (certs)</th>
            </tr>
          </thead>
          <tbody>
            {corp.stockClasses.map((sc) => {
              const subscribed = sc.subscriptions.reduce((a, s) => a + s.sharesSubscribed, 0);
              const issued = sc.certificates.reduce((a, c) => a + c.shares, 0);
              return (
                <tr key={sc.id} className="border-t border-slate-100">
                  <td className={tdCls}>{sc.name}</td>
                  <td className={tdCls}>{formatPhp(sc.parValue)}</td>
                  <td className={tdCls}>{sc.authorizedShares.toLocaleString()}</td>
                  <td className={tdCls}>{subscribed.toLocaleString()}</td>
                  <td className={tdCls}>{issued.toLocaleString()}</td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </Card>

      <Card title="Directors & officers">
        {corp.officers.length === 0 ? (
          <EmptyState>
            No directors or officers on record. Add the President and Corporate Secretary — they
            are used as signatories on generated documents.
          </EmptyState>
        ) : (
          <ul className="mb-4 divide-y divide-slate-100">
            {corp.officers.map((o) => (
              <li key={o.id} className="flex justify-between py-2 text-sm">
                <span>{o.name}</span>
                <span className="text-slate-500">
                  {o.position}
                  {o.isDirector && o.position !== "Director" ? " · Director" : ""}
                </span>
              </li>
            ))}
          </ul>
        )}
        <form action={createOfficerForCorp} className="grid grid-cols-2 gap-2">
          <Field label="Name">
            <input name="name" required className={inputCls} />
          </Field>
          <Field label="Position">
            <select name="position" className={inputCls}>
              <option>Director</option>
              <option>Chairperson</option>
              <option>President</option>
              <option>Corporate Secretary</option>
              <option>Treasurer</option>
              <option>Compliance Officer</option>
            </select>
          </Field>
          <Field label="Email">
            <input name="email" type="email" className={inputCls} />
          </Field>
          <label className="flex items-end gap-2 pb-2 text-sm">
            <input type="checkbox" name="isDirector" /> Member of the Board
          </label>
          <div className="col-span-2">
            <Button>Add officer</Button>
          </div>
        </form>
      </Card>
    </div>
  );
}
