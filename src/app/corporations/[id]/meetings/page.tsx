import Link from "next/link";
import { prisma } from "@/lib/prisma";
import { createMeeting } from "@/lib/actions";
import {
  MEETING_TYPE_LABELS,
  MeetingType,
  NOTICE_LEAD_DAYS,
  formatDateTimePH,
  noticeStatus,
} from "@/lib/compliance";
import { Badge, Button, Card, EmptyState, Field, inputCls } from "@/components/ui";

export const dynamic = "force-dynamic";

export default async function MeetingsPage({
  params,
}: PageProps<"/corporations/[id]/meetings">) {
  const { id } = await params;
  const meetings = await prisma.meeting.findMany({
    where: { corporationId: id },
    include: { notices: true, minutes: true },
    orderBy: { scheduledAt: "desc" },
  });
  const addMeeting = createMeeting.bind(null, id);

  return (
    <div className="grid gap-6 lg:grid-cols-3">
      <div className="lg:col-span-2">
        <Card title="Meetings">
          {meetings.length === 0 ? (
            <EmptyState>No meetings yet — schedule one on the right.</EmptyState>
          ) : (
            <ul className="divide-y divide-slate-100">
              {meetings.map((m) => {
                const sent = m.notices.find((n) => n.sentAt)?.sentAt ?? null;
                const status = noticeStatus(m.type as MeetingType, m.scheduledAt, sent);
                return (
                  <li key={m.id} className="flex items-center justify-between gap-3 py-3">
                    <div>
                      <Link
                        href={`/corporations/${id}/meetings/${m.id}`}
                        className="text-sm font-medium hover:underline"
                      >
                        {MEETING_TYPE_LABELS[m.type as MeetingType]}
                      </Link>
                      <p className="text-xs text-slate-500">
                        {formatDateTimePH(m.scheduledAt)}
                        {m.venue ? ` · ${m.venue}` : ""}
                        {m.minutes ? ` · minutes: ${m.minutes.status.toLowerCase()}` : ""}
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

      <Card title="Schedule a meeting">
        <form action={addMeeting} className="space-y-3">
          <Field label="Type">
            <select name="type" className={inputCls}>
              {(Object.keys(MEETING_TYPE_LABELS) as MeetingType[]).map((t) => (
                <option key={t} value={t}>
                  {MEETING_TYPE_LABELS[t]} (notice ≥ {NOTICE_LEAD_DAYS[t]} days)
                </option>
              ))}
            </select>
          </Field>
          <Field label="Date & time">
            <input name="scheduledAt" type="datetime-local" required className={inputCls} />
          </Field>
          <Field label="Venue">
            <input
              name="venue"
              className={inputCls}
              placeholder="Principal office / video conference"
            />
          </Field>
          <Field label="Agenda (one item per line)">
            <textarea name="agenda" rows={5} className={inputCls} />
          </Field>
          <Button>Schedule meeting</Button>
        </form>
      </Card>
    </div>
  );
}
