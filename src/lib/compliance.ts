/**
 * Notice-period rules under the Revised Corporation Code of the Philippines
 * (Republic Act No. 11232). Defaults apply unless the bylaws provide otherwise.
 */

export type MeetingType =
  | "ANNUAL_STOCKHOLDERS"
  | "SPECIAL_STOCKHOLDERS"
  | "REGULAR_BOARD"
  | "SPECIAL_BOARD";

export const MEETING_TYPE_LABELS: Record<MeetingType, string> = {
  ANNUAL_STOCKHOLDERS: "Annual Stockholders' Meeting",
  SPECIAL_STOCKHOLDERS: "Special Stockholders' Meeting",
  REGULAR_BOARD: "Regular Board of Directors' Meeting",
  SPECIAL_BOARD: "Special Board of Directors' Meeting",
};

/** Minimum written-notice lead time in days, per RA 11232. */
export const NOTICE_LEAD_DAYS: Record<MeetingType, number> = {
  ANNUAL_STOCKHOLDERS: 21, // Sec. 49: at least 21 days prior to the meeting
  SPECIAL_STOCKHOLDERS: 7, // Sec. 49: at least 1 week prior to the meeting
  REGULAR_BOARD: 2, // Sec. 52: at least 2 days prior
  SPECIAL_BOARD: 2, // Sec. 52: at least 2 days prior
};

export const NOTICE_LEGAL_BASIS: Record<MeetingType, string> = {
  ANNUAL_STOCKHOLDERS: "Section 49, RA 11232 (at least 21 days' written notice)",
  SPECIAL_STOCKHOLDERS: "Section 49, RA 11232 (at least 1 week's written notice)",
  REGULAR_BOARD: "Section 52, RA 11232 (at least 2 days' written notice)",
  SPECIAL_BOARD: "Section 52, RA 11232 (at least 2 days' written notice)",
};

/** Latest date the notice may be sent for a meeting on `meetingDate`. */
export function noticeDeadline(type: MeetingType, meetingDate: Date): Date {
  const d = new Date(meetingDate);
  d.setDate(d.getDate() - NOTICE_LEAD_DAYS[type]);
  return d;
}

export function noticeStatus(
  type: MeetingType,
  meetingDate: Date,
  noticeSentAt: Date | null | undefined,
  now: Date = new Date()
): { ok: boolean; label: string } {
  const deadline = noticeDeadline(type, meetingDate);
  if (noticeSentAt) {
    return noticeSentAt <= deadline
      ? { ok: true, label: "Notice sent on time" }
      : { ok: false, label: "Notice sent late (short notice — obtain waivers)" };
  }
  if (now > deadline) {
    return { ok: false, label: "Notice deadline passed — notice not yet sent" };
  }
  const daysLeft = Math.ceil((deadline.getTime() - now.getTime()) / 86_400_000);
  return { ok: true, label: `Notice due in ${daysLeft} day${daysLeft === 1 ? "" : "s"}` };
}

export function formatDatePH(d: Date): string {
  return d.toLocaleDateString("en-PH", {
    year: "numeric",
    month: "long",
    day: "numeric",
    timeZone: "Asia/Manila",
  });
}

export function formatDateTimePH(d: Date): string {
  return d.toLocaleString("en-PH", {
    year: "numeric",
    month: "long",
    day: "numeric",
    hour: "numeric",
    minute: "2-digit",
    timeZone: "Asia/Manila",
  });
}

export function formatPhp(n: number): string {
  return new Intl.NumberFormat("en-PH", {
    style: "currency",
    currency: "PHP",
    minimumFractionDigits: 2,
  }).format(n);
}
