import Link from "next/link";
import { prisma } from "@/lib/prisma";
import { createCorporation } from "@/lib/actions";
import {
  MEETING_TYPE_LABELS,
  MeetingType,
  formatDateTimePH,
  noticeStatus,
} from "@/lib/compliance";
import { Badge, Button, Card, EmptyState, Field, inputCls } from "@/components/ui";

export const dynamic = "force-dynamic";

export default async function Dashboard() {
  const corporations = await prisma.corporation.findMany({
    include: {
      _count: { select: { stockholders: true, meetings: true, documents: true } },
    },
    orderBy: { createdAt: "asc" },
  });
  const upcoming = await prisma.meeting.findMany({
    where: { scheduledAt: { gte: new Date() }, status: "SCHEDULED" },
    include: { corporation: true, notices: true },
    orderBy: { scheduledAt: "asc" },
    take: 10,
  });

  return (
    <div className="grid gap-6 lg:grid-cols-3">
      <div className="lg:col-span-2 space-y-6">
        <Card title="Corporations">
          {corporations.length === 0 ? (
            <EmptyState>No corporations yet — add your first client corporation on the right.</EmptyState>
          ) : (
            <ul className="divide-y divide-slate-100">
              {corporations.map((c) => (
                <li key={c.id} className="py-3">
                  <Link
                    href={`/corporations/${c.id}`}
                    className="font-medium text-slate-900 hover:underline"
                  >
                    {c.name}
                  </Link>
                  <p className="text-xs text-slate-500">
                    {c.secRegistrationNo ? `SEC Reg. No. ${c.secRegistrationNo} · ` : ""}
                    {c._count.stockholders} stockholder{c._count.stockholders === 1 ? "" : "s"} ·{" "}
                    {c._count.meetings} meeting{c._count.meetings === 1 ? "" : "s"} ·{" "}
                    {c._count.documents} document{c._count.documents === 1 ? "" : "s"}
                  </p>
                </li>
              ))}
            </ul>
          )}
        </Card>

        <Card title="Upcoming meetings & notice deadlines">
          {upcoming.length === 0 ? (
            <EmptyState>No upcoming meetings scheduled.</EmptyState>
          ) : (
            <ul className="divide-y divide-slate-100">
              {upcoming.map((m) => {
                const sent = m.notices.find((n) => n.sentAt)?.sentAt ?? null;
                const status = noticeStatus(m.type as MeetingType, m.scheduledAt, sent);
                return (
                  <li key={m.id} className="flex items-center justify-between gap-3 py-3">
                    <div>
                      <Link
                        href={`/corporations/${m.corporationId}/meetings/${m.id}`}
                        className="text-sm font-medium hover:underline"
                      >
                        {MEETING_TYPE_LABELS[m.type as MeetingType]}
                      </Link>
                      <p className="text-xs text-slate-500">
                        {m.corporation.name} · {formatDateTimePH(m.scheduledAt)}
                      </p>
                    </div>
                    <Badge ok={status.ok}>{status.label}</Badge>
                  </li>
                );
              })}
            </ul>
          )}
        </Card>
      </div>

      <Card title="New corporation">
        <form action={createCorporation} className="space-y-3">
          <Field label="Corporate name">
            <input name="name" required className={inputCls} placeholder="ABC Holdings, Inc." />
          </Field>
          <Field label="SEC registration no.">
            <input name="secRegistrationNo" className={inputCls} />
          </Field>
          <Field label="TIN">
            <input name="tin" className={inputCls} />
          </Field>
          <Field label="Principal office">
            <input name="principalOffice" className={inputCls} placeholder="Makati City, Metro Manila" />
          </Field>
          <Field label="Fiscal year end">
            <input name="fiscalYearEnd" className={inputCls} placeholder="December 31" />
          </Field>
          <div className="grid grid-cols-3 gap-2">
            <Field label="Stock class">
              <input name="stockClassName" defaultValue="Common" className={inputCls} />
            </Field>
            <Field label="Par value (₱)">
              <input name="parValue" type="number" step="0.01" defaultValue="1" className={inputCls} />
            </Field>
            <Field label="Authorized shares">
              <input name="authorizedShares" type="number" defaultValue="1000000" className={inputCls} />
            </Field>
          </div>
          <Button>Create corporation</Button>
        </form>
      </Card>
    </div>
  );
}
