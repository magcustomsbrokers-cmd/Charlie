"use server";

import { revalidatePath } from "next/cache";
import { redirect } from "next/navigation";
import { prisma } from "./prisma";
import { MeetingType, MEETING_TYPE_LABELS } from "./compliance";
import {
  meetingNoticeTemplate,
  minutesTemplate,
  stockCertificateTemplate,
  subscriptionAgreementTemplate,
  CorpInfo,
} from "./templates";
import { refineDraft, checkConflicts } from "./ai";

async function corpInfo(corporationId: string): Promise<CorpInfo> {
  const corp = await prisma.corporation.findUniqueOrThrow({
    where: { id: corporationId },
    include: { officers: true },
  });
  return {
    name: corp.name,
    secRegistrationNo: corp.secRegistrationNo,
    principalOffice: corp.principalOffice,
    president: corp.officers.find((o) => o.position === "President")?.name ?? null,
    corporateSecretary:
      corp.officers.find((o) => o.position === "Corporate Secretary")?.name ?? null,
  };
}

// ---------------------------------------------------------------------------
// Corporations, stockholders, officers
// ---------------------------------------------------------------------------
export async function createCorporation(formData: FormData) {
  const corp = await prisma.corporation.create({
    data: {
      name: String(formData.get("name")),
      secRegistrationNo: String(formData.get("secRegistrationNo") || "") || null,
      tin: String(formData.get("tin") || "") || null,
      principalOffice: String(formData.get("principalOffice") || "") || null,
      fiscalYearEnd: String(formData.get("fiscalYearEnd") || "") || null,
      stockClasses: {
        create: {
          name: String(formData.get("stockClassName") || "Common"),
          parValue: Number(formData.get("parValue") || 1),
          authorizedShares: Number(formData.get("authorizedShares") || 0),
        },
      },
    },
  });
  revalidatePath("/");
  redirect(`/corporations/${corp.id}`);
}

export async function createStockholder(corporationId: string, formData: FormData) {
  await prisma.stockholder.create({
    data: {
      corporationId,
      name: String(formData.get("name")),
      address: String(formData.get("address") || "") || null,
      nationality: String(formData.get("nationality") || "") || null,
      tin: String(formData.get("tin") || "") || null,
      email: String(formData.get("email") || "") || null,
    },
  });
  revalidatePath(`/corporations/${corporationId}/stockholders`);
}

export async function createOfficer(corporationId: string, formData: FormData) {
  await prisma.officer.create({
    data: {
      corporationId,
      name: String(formData.get("name")),
      position: String(formData.get("position")),
      isDirector: formData.get("isDirector") === "on",
      email: String(formData.get("email") || "") || null,
    },
  });
  revalidatePath(`/corporations/${corporationId}`);
}

// ---------------------------------------------------------------------------
// Subscriptions → subscription agreement (AI-drafted)
// ---------------------------------------------------------------------------
export async function createSubscription(corporationId: string, formData: FormData) {
  const stockholderId = String(formData.get("stockholderId"));
  const stockClassId = String(formData.get("stockClassId"));
  const shares = Number(formData.get("shares"));
  const pricePerShare = Number(formData.get("pricePerShare"));
  const amountPaid = Number(formData.get("amountPaid") || 0);

  const [corp, stockholder, stockClass] = await Promise.all([
    corpInfo(corporationId),
    prisma.stockholder.findUniqueOrThrow({ where: { id: stockholderId } }),
    prisma.stockClass.findUniqueOrThrow({ where: { id: stockClassId } }),
  ]);

  const template = subscriptionAgreementTemplate({
    corp,
    subscriberName: stockholder.name,
    subscriberAddress: stockholder.address,
    shares,
    className: stockClass.name,
    parValue: stockClass.parValue,
    pricePerShare,
    amountPaid,
    date: new Date(),
  });
  const { content, usedAi } = await refineDraft({
    kind: "Subscription Agreement",
    template,
  });

  const document = await prisma.document.create({
    data: {
      corporationId,
      type: "SUBSCRIPTION_AGREEMENT",
      title: `Subscription Agreement — ${stockholder.name} (${shares.toLocaleString()} ${stockClass.name} shares)`,
      content,
      generatedByAi: usedAi,
    },
  });
  await prisma.subscription.create({
    data: {
      stockholderId,
      stockClassId,
      sharesSubscribed: shares,
      pricePerShare,
      amountPaid,
      documentId: document.id,
    },
  });
  revalidatePath(`/corporations/${corporationId}/stockholders`);
  redirect(`/corporations/${corporationId}/documents/${document.id}`);
}

// ---------------------------------------------------------------------------
// Stock certificates + stock & transfer book
// ---------------------------------------------------------------------------
export async function issueCertificate(corporationId: string, formData: FormData) {
  const stockholderId = String(formData.get("stockholderId"));
  const stockClassId = String(formData.get("stockClassId"));
  const shares = Number(formData.get("shares"));
  const certificateNo = String(formData.get("certificateNo"));

  const [corp, stockholder, stockClass] = await Promise.all([
    corpInfo(corporationId),
    prisma.stockholder.findUniqueOrThrow({ where: { id: stockholderId } }),
    prisma.stockClass.findUniqueOrThrow({ where: { id: stockClassId } }),
  ]);

  const dateIssued = new Date();
  const template = stockCertificateTemplate({
    corp,
    certificateNo,
    stockholderName: stockholder.name,
    shares,
    className: stockClass.name,
    parValue: stockClass.parValue,
    dateIssued,
  });
  const { content, usedAi } = await refineDraft({ kind: "Stock Certificate", template });

  const document = await prisma.document.create({
    data: {
      corporationId,
      type: "STOCK_CERTIFICATE",
      title: `Stock Certificate No. ${certificateNo} — ${stockholder.name}`,
      content,
      generatedByAi: usedAi,
    },
  });
  await prisma.stockCertificate.create({
    data: {
      certificateNo,
      stockholderId,
      stockClassId,
      shares,
      dateIssued,
      documentId: document.id,
    },
  });
  await prisma.transferBookEntry.create({
    data: {
      corporationId,
      type: "ISSUANCE",
      toStockholderId: stockholderId,
      certificateNos: certificateNo,
      shares,
      notes: `Original issuance of Certificate No. ${certificateNo} (${stockClass.name})`,
    },
  });
  revalidatePath(`/corporations/${corporationId}/stock-book`);
  redirect(`/corporations/${corporationId}/documents/${document.id}`);
}

export async function recordTransfer(corporationId: string, formData: FormData) {
  const fromStockholderId = String(formData.get("fromStockholderId"));
  const toStockholderId = String(formData.get("toStockholderId"));
  const certificateNos = String(formData.get("certificateNos") || "") || null;
  const shares = Number(formData.get("shares"));
  const considerationPhp = Number(formData.get("considerationPhp") || 0) || null;

  await prisma.transferBookEntry.create({
    data: {
      corporationId,
      type: "TRANSFER",
      fromStockholderId,
      toStockholderId,
      certificateNos,
      shares,
      considerationPhp,
      notes: String(formData.get("notes") || "") || null,
    },
  });
  if (certificateNos) {
    await prisma.stockCertificate.updateMany({
      where: {
        certificateNo: { in: certificateNos.split(",").map((s) => s.trim()) },
        stockholderId: fromStockholderId,
      },
      data: { status: "TRANSFERRED" },
    });
  }
  revalidatePath(`/corporations/${corporationId}/stock-book`);
}

// ---------------------------------------------------------------------------
// Meetings, notices, minutes, resolutions
// ---------------------------------------------------------------------------
export async function createMeeting(corporationId: string, formData: FormData) {
  const meeting = await prisma.meeting.create({
    data: {
      corporationId,
      type: String(formData.get("type")),
      scheduledAt: new Date(String(formData.get("scheduledAt"))),
      venue: String(formData.get("venue") || "") || null,
      agenda: String(formData.get("agenda") || "") || null,
    },
  });
  revalidatePath(`/corporations/${corporationId}/meetings`);
  redirect(`/corporations/${corporationId}/meetings/${meeting.id}`);
}

export async function generateNotice(meetingId: string, formData: FormData) {
  const meeting = await prisma.meeting.findUniqueOrThrow({ where: { id: meetingId } });
  const corp = await corpInfo(meeting.corporationId);
  const template = meetingNoticeTemplate({
    corp,
    type: meeting.type as MeetingType,
    scheduledAt: meeting.scheduledAt,
    venue: meeting.venue,
    agenda: meeting.agenda,
  });
  const { content, usedAi } = await refineDraft({
    kind: `Notice of ${MEETING_TYPE_LABELS[meeting.type as MeetingType]}`,
    template,
    instructions: String(formData.get("instructions") || "") || undefined,
  });
  await prisma.notice.create({ data: { meetingId, body: content } });
  await prisma.document.create({
    data: {
      corporationId: meeting.corporationId,
      type: meeting.type.includes("STOCKHOLDERS")
        ? "NOTICE_ASM"
        : meeting.type === "REGULAR_BOARD"
          ? "NOTICE_REGULAR_BOARD"
          : "NOTICE_SPECIAL_BOARD",
      title: `Notice — ${MEETING_TYPE_LABELS[meeting.type as MeetingType]} (${meeting.scheduledAt.toISOString().slice(0, 10)})`,
      content,
      generatedByAi: usedAi,
    },
  });
  revalidatePath(`/corporations/${meeting.corporationId}/meetings/${meetingId}`);
}

export async function markNoticeSent(noticeId: string, formData: FormData) {
  const recipients = String(formData.get("recipients") || "") || null;
  const notice = await prisma.notice.update({
    where: { id: noticeId },
    data: { sentAt: new Date(), recipients },
    include: { meeting: true },
  });
  revalidatePath(
    `/corporations/${notice.meeting.corporationId}/meetings/${notice.meetingId}`
  );
}

export async function draftMinutes(meetingId: string, formData: FormData) {
  const meeting = await prisma.meeting.findUniqueOrThrow({
    where: { id: meetingId },
    include: { corporation: { include: { officers: true, stockholders: true } } },
  });
  const corp = await corpInfo(meeting.corporationId);
  const isStockholders = meeting.type.includes("STOCKHOLDERS");
  const attendees = isStockholders
    ? meeting.corporation.stockholders.map((s) => s.name)
    : meeting.corporation.officers.filter((o) => o.isDirector).map((o) => o.name);

  const template = minutesTemplate({
    corp,
    type: meeting.type as MeetingType,
    scheduledAt: meeting.scheduledAt,
    venue: meeting.venue,
    agenda: meeting.agenda,
    attendees: attendees.length ? attendees : undefined,
  });
  const { content, usedAi } = await refineDraft({
    kind: `Minutes of ${MEETING_TYPE_LABELS[meeting.type as MeetingType]}`,
    template,
    instructions: String(formData.get("instructions") || "") || undefined,
  });

  await prisma.minutes.upsert({
    where: { meetingId },
    create: { meetingId, body: content },
    update: { body: content, status: "DRAFT" },
  });
  await prisma.document.create({
    data: {
      corporationId: meeting.corporationId,
      type: isStockholders ? "MINUTES_STOCKHOLDERS" : "MINUTES_BOARD",
      title: `Minutes — ${MEETING_TYPE_LABELS[meeting.type as MeetingType]} (${meeting.scheduledAt.toISOString().slice(0, 10)})`,
      content,
      generatedByAi: usedAi,
    },
  });
  revalidatePath(`/corporations/${meeting.corporationId}/meetings/${meetingId}`);
}

export async function updateMinutes(meetingId: string, formData: FormData) {
  const minutes = await prisma.minutes.update({
    where: { meetingId },
    data: {
      body: String(formData.get("body")),
      status: String(formData.get("status") || "DRAFT"),
    },
    include: { meeting: true },
  });
  revalidatePath(
    `/corporations/${minutes.meeting.corporationId}/meetings/${meetingId}`
  );
}

export async function addResolution(meetingId: string, formData: FormData) {
  const minutes = await prisma.minutes.findUniqueOrThrow({
    where: { meetingId },
    include: { meeting: true },
  });
  await prisma.resolution.create({
    data: {
      minutesId: minutes.id,
      number: String(formData.get("number")),
      title: String(formData.get("title")),
      body: String(formData.get("body")),
    },
  });
  revalidatePath(
    `/corporations/${minutes.meeting.corporationId}/meetings/${meetingId}`
  );
}

export async function runConflictCheck(
  corporationId: string,
  _prev: { analysis: string; usedAi: boolean } | null,
  formData: FormData
): Promise<{ analysis: string; usedAi: boolean }> {
  const draft = String(formData.get("draft") || "");
  if (!draft.trim()) return { analysis: "Paste a draft resolution to check.", usedAi: false };
  const prior = await prisma.resolution.findMany({
    where: { minutes: { meeting: { corporationId } } },
    include: { minutes: { include: { meeting: true } } },
    orderBy: { createdAt: "desc" },
    take: 100,
  });
  return checkConflicts({
    draft,
    prior: prior.map((r) => ({
      number: r.number,
      title: r.title,
      body: r.body,
      meetingDate: r.minutes.meeting.scheduledAt.toISOString().slice(0, 10),
      meetingType: MEETING_TYPE_LABELS[r.minutes.meeting.type as MeetingType],
    })),
  });
}

// ---------------------------------------------------------------------------
// Financial statements
// ---------------------------------------------------------------------------
export async function createFinancialStatement(corporationId: string, formData: FormData) {
  const num = (k: string) => {
    const v = String(formData.get(k) || "");
    return v ? Number(v) : null;
  };
  await prisma.financialStatement.create({
    data: {
      corporationId,
      fiscalYear: Number(formData.get("fiscalYear")),
      periodEnd: new Date(String(formData.get("periodEnd"))),
      type: String(formData.get("type") || "AUDITED"),
      totalAssets: num("totalAssets"),
      totalLiabilities: num("totalLiabilities"),
      totalEquity: num("totalEquity"),
      revenue: num("revenue"),
      netIncome: num("netIncome"),
      filedWithSec: formData.get("filedWithSec") === "on",
      filedAt: formData.get("filedWithSec") === "on" ? new Date() : null,
      notes: String(formData.get("notes") || "") || null,
    },
  });
  revalidatePath(`/corporations/${corporationId}/financials`);
}
