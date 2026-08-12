import { notFound } from "next/navigation";
import { prisma } from "@/lib/prisma";
import {
  addResolution,
  draftMinutes,
  generateNotice,
  markNoticeSent,
  updateMinutes,
} from "@/lib/actions";
import {
  MEETING_TYPE_LABELS,
  MeetingType,
  NOTICE_LEGAL_BASIS,
  formatDatePH,
  formatDateTimePH,
  noticeDeadline,
  noticeStatus,
} from "@/lib/compliance";
import ConflictChecker from "@/components/ConflictChecker";
import { Badge, Button, Card, EmptyState, Field, inputCls } from "@/components/ui";

export const dynamic = "force-dynamic";

export default async function MeetingDetail({
  params,
}: PageProps<"/corporations/[id]/meetings/[meetingId]">) {
  const { id, meetingId } = await params;
  const meeting = await prisma.meeting.findUnique({
    where: { id: meetingId },
    include: {
      notices: { orderBy: { createdAt: "desc" } },
      minutes: { include: { resolutions: { orderBy: { createdAt: "asc" } } } },
    },
  });
  if (!meeting || meeting.corporationId !== id) notFound();

  const type = meeting.type as MeetingType;
  const sent = meeting.notices.find((n) => n.sentAt)?.sentAt ?? null;
  const status = noticeStatus(type, meeting.scheduledAt, sent);
  const genNotice = generateNotice.bind(null, meetingId);
  const draft = draftMinutes.bind(null, meetingId);
  const saveMinutes = updateMinutes.bind(null, meetingId);
  const addRes = addResolution.bind(null, meetingId);

  return (
    <div className="space-y-6">
      <Card title={MEETING_TYPE_LABELS[type]}>
        <div className="flex flex-wrap items-center gap-x-6 gap-y-1 text-sm">
          <span>{formatDateTimePH(meeting.scheduledAt)}</span>
          <span>{meeting.venue ?? "Venue TBD"}</span>
          <Badge ok={status.ok}>{status.label}</Badge>
        </div>
        <p className="mt-2 text-xs text-slate-500">
          {NOTICE_LEGAL_BASIS[type]} — notice deadline:{" "}
          {formatDatePH(noticeDeadline(type, meeting.scheduledAt))}
        </p>
        {meeting.agenda && (
          <div className="mt-3">
            <h3 className="text-xs font-semibold uppercase text-slate-500">Agenda</h3>
            <ol className="mt-1 list-decimal pl-5 text-sm">
              {meeting.agenda
                .split("\n")
                .filter(Boolean)
                .map((a, i) => (
                  <li key={i}>{a}</li>
                ))}
            </ol>
          </div>
        )}
      </Card>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card title="Notice">
          {meeting.notices.length === 0 ? (
            <EmptyState>No notice generated yet.</EmptyState>
          ) : (
            <div className="space-y-4">
              {meeting.notices.map((n) => (
                <div key={n.id} className="rounded-md border border-slate-200 p-3">
                  <div className="mb-2 flex items-center justify-between">
                    <span className="text-xs text-slate-500">
                      Generated {formatDateTimePH(n.createdAt)}
                    </span>
                    {n.sentAt ? (
                      <Badge ok>Sent {formatDatePH(n.sentAt)}</Badge>
                    ) : (
                      <form action={markNoticeSent.bind(null, n.id)} className="flex gap-2">
                        <input
                          name="recipients"
                          placeholder="recipient emails (comma-separated)"
                          className={`${inputCls} w-64`}
                        />
                        <Button variant="secondary">Mark sent</Button>
                      </form>
                    )}
                  </div>
                  <pre className="max-h-72 overflow-auto whitespace-pre-wrap font-sans text-xs">
                    {n.body}
                  </pre>
                </div>
              ))}
            </div>
          )}
          <form action={genNotice} className="mt-4 space-y-2">
            <Field label="Drafting instructions for the AI (optional)">
              <input
                name="instructions"
                className={inputCls}
                placeholder="e.g. include Zoom link placeholder, note record date"
              />
            </Field>
            <Button>Generate notice</Button>
          </form>
        </Card>

        <Card title="Minutes">
          {meeting.minutes ? (
            <form action={saveMinutes} className="space-y-2">
              <textarea
                name="body"
                rows={16}
                defaultValue={meeting.minutes.body}
                className={`${inputCls} font-mono text-xs`}
              />
              <div className="flex items-center gap-2">
                <select
                  name="status"
                  defaultValue={meeting.minutes.status}
                  className={`${inputCls} w-32`}
                >
                  <option value="DRAFT">Draft</option>
                  <option value="FINAL">Final</option>
                </select>
                <Button>Save minutes</Button>
              </div>
            </form>
          ) : (
            <EmptyState>No minutes drafted yet.</EmptyState>
          )}
          <form action={draft} className="mt-4 space-y-2">
            <Field label="Drafting instructions for the AI (optional)">
              <input
                name="instructions"
                className={inputCls}
                placeholder="e.g. board approved the 2026 budget of ₱10M; elected officers"
              />
            </Field>
            <Button variant="secondary">
              {meeting.minutes ? "Re-draft minutes with AI" : "Draft minutes with AI"}
            </Button>
          </form>
        </Card>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <Card title="Resolutions adopted">
          {!meeting.minutes || meeting.minutes.resolutions.length === 0 ? (
            <EmptyState>
              {meeting.minutes
                ? "No resolutions recorded for this meeting."
                : "Draft the minutes first, then record the resolutions adopted."}
            </EmptyState>
          ) : (
            <ul className="space-y-3">
              {meeting.minutes.resolutions.map((r) => (
                <li key={r.id} className="rounded-md border border-slate-200 p-3">
                  <p className="text-sm font-medium">
                    {r.number} — {r.title}
                  </p>
                  <p className="mt-1 whitespace-pre-wrap text-sm text-slate-600">{r.body}</p>
                </li>
              ))}
            </ul>
          )}
          {meeting.minutes && (
            <form action={addRes} className="mt-4 grid gap-2">
              <div className="grid grid-cols-3 gap-2">
                <Field label="Resolution no.">
                  <input name="number" required className={inputCls} placeholder="BR-2026-001" />
                </Field>
                <div className="col-span-2">
                  <Field label="Title">
                    <input name="title" required className={inputCls} />
                  </Field>
                </div>
              </div>
              <Field label="Resolved clause">
                <textarea
                  name="body"
                  rows={3}
                  required
                  className={inputCls}
                  placeholder="that the Corporation be authorized to…"
                />
              </Field>
              <Button variant="secondary">Record resolution</Button>
            </form>
          )}
        </Card>

        <Card title="AI conflict check vs. prior resolutions">
          <ConflictChecker corporationId={id} />
        </Card>
      </div>
    </div>
  );
}
