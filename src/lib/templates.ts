import {
  MEETING_TYPE_LABELS,
  MeetingType,
  NOTICE_LEGAL_BASIS,
  formatDatePH,
  formatDateTimePH,
  formatPhp,
} from "./compliance";

export interface CorpInfo {
  name: string;
  secRegistrationNo?: string | null;
  principalOffice?: string | null;
  president?: string | null;
  corporateSecretary?: string | null;
}

// ---------------------------------------------------------------------------
// 1) Stock certificate
// ---------------------------------------------------------------------------
export function stockCertificateTemplate(args: {
  corp: CorpInfo;
  certificateNo: string;
  stockholderName: string;
  shares: number;
  className: string;
  parValue: number;
  dateIssued: Date;
}): string {
  const { corp, certificateNo, stockholderName, shares, className, parValue, dateIssued } = args;
  return `CERTIFICATE OF STOCK

Certificate No. ${certificateNo}\t\tNo. of Shares: ${shares.toLocaleString()}

${corp.name.toUpperCase()}
${corp.principalOffice ?? ""}
SEC Registration No. ${corp.secRegistrationNo ?? "____________"}

THIS CERTIFIES that ${stockholderName.toUpperCase()} is the registered owner of ${shares.toLocaleString()} fully paid and non-assessable ${className} shares of the capital stock of ${corp.name.toUpperCase()}, with a par value of ${formatPhp(parValue)} per share, transferable only on the books of the Corporation by the holder hereof in person or by attorney upon surrender of this Certificate properly endorsed.

IN WITNESS WHEREOF, the Corporation has caused this Certificate to be signed by its duly authorized officers and its corporate seal to be hereunto affixed at ${corp.principalOffice ?? "its principal office"}, Philippines, this ${formatDatePH(dateIssued)}.


____________________________\t\t____________________________
${corp.president ?? "PRESIDENT"}\t\t${corp.corporateSecretary ?? "CORPORATE SECRETARY"}
President\t\tCorporate Secretary

NOTE: Issued pursuant to Section 62 of the Revised Corporation Code (RA 11232). No certificate of stock shall be issued to a subscriber until the full amount of the subscription, together with interest and expenses (in case of delinquent shares), if any is due, has been paid.`;
}

// ---------------------------------------------------------------------------
// 2) Subscription agreement
// ---------------------------------------------------------------------------
export function subscriptionAgreementTemplate(args: {
  corp: CorpInfo;
  subscriberName: string;
  subscriberAddress?: string | null;
  shares: number;
  className: string;
  parValue: number;
  pricePerShare: number;
  amountPaid: number;
  date: Date;
}): string {
  const total = args.shares * args.pricePerShare;
  const balance = total - args.amountPaid;
  return `SUBSCRIPTION AGREEMENT

KNOW ALL MEN BY THESE PRESENTS:

This Subscription Agreement is entered into on ${formatDatePH(args.date)} by and between:

${args.corp.name.toUpperCase()}, a corporation duly organized and existing under Philippine law, with SEC Registration No. ${args.corp.secRegistrationNo ?? "____________"} and principal office at ${args.corp.principalOffice ?? "____________"} (the "Corporation");

— and —

${args.subscriberName.toUpperCase()}, of legal age, with address at ${args.subscriberAddress ?? "____________"} (the "Subscriber").

WITNESSETH:

1. SUBSCRIPTION. The Subscriber hereby subscribes to ${args.shares.toLocaleString()} ${args.className} shares of the capital stock of the Corporation, with a par value of ${formatPhp(args.parValue)} per share, at a subscription price of ${formatPhp(args.pricePerShare)} per share, for a total subscription price of ${formatPhp(total)}.

2. PAYMENT. The Subscriber has paid the amount of ${formatPhp(args.amountPaid)} upon execution hereof${balance > 0 ? `, and the balance of ${formatPhp(balance)} shall be payable upon call by the Board of Directors, in accordance with Sections 65 to 69 of the Revised Corporation Code (RA 11232)` : ", representing full payment of the subscription"}.

3. CERTIFICATE. Pursuant to Section 63 of the Revised Corporation Code, no certificate of stock shall be issued to the Subscriber until the full amount of the subscription has been paid.

4. GOVERNING LAW. This Agreement shall be governed by the laws of the Republic of the Philippines.

IN WITNESS WHEREOF, the parties have hereunto set their hands on the date and at the place first above written.


${args.corp.name.toUpperCase()}

By: ____________________________
${args.corp.president ?? "President"}


SUBSCRIBER

____________________________
${args.subscriberName.toUpperCase()}

SIGNED IN THE PRESENCE OF:

____________________________\t\t____________________________`;
}

// ---------------------------------------------------------------------------
// 3) Meeting notices
// ---------------------------------------------------------------------------
export function meetingNoticeTemplate(args: {
  corp: CorpInfo;
  type: MeetingType;
  scheduledAt: Date;
  venue?: string | null;
  agenda?: string | null;
  noticeDate?: Date;
}): string {
  const label = MEETING_TYPE_LABELS[args.type];
  const isStockholders = args.type.includes("STOCKHOLDERS");
  const addressee = isStockholders ? "ALL STOCKHOLDERS" : "ALL MEMBERS OF THE BOARD OF DIRECTORS";
  const agendaItems = (args.agenda ?? "")
    .split("\n")
    .map((s) => s.trim())
    .filter(Boolean);
  const defaultAgenda = isStockholders
    ? [
        "Call to order",
        "Certification of notice and quorum",
        "Approval of the minutes of the previous meeting",
        "Presentation of the President's report",
        "Approval of the audited financial statements",
        "Ratification of the acts of the Board of Directors and Management",
        "Election of directors",
        "Appointment of external auditor",
        "Other matters",
        "Adjournment",
      ]
    : [
        "Call to order",
        "Proof of notice and quorum",
        "Approval of the minutes of the previous meeting",
        "Matters for board action",
        "Other matters",
        "Adjournment",
      ];
  const items = agendaItems.length ? agendaItems : defaultAgenda;

  return `${args.corp.name.toUpperCase()}
${args.corp.principalOffice ?? ""}

NOTICE OF ${label.toUpperCase()}

TO: ${addressee}

NOTICE IS HEREBY GIVEN that the ${label} of ${args.corp.name.toUpperCase()} will be held on ${formatDateTimePH(args.scheduledAt)} at ${args.venue ?? "the principal office of the Corporation"}, with the following agenda:

${items.map((it, i) => `${i + 1}. ${it}`).join("\n")}
${
  isStockholders
    ? `
Stockholders who cannot attend may designate proxies in accordance with Section 57 of the Revised Corporation Code and the Corporation's bylaws. Proxies must be received by the Corporate Secretary before the scheduled meeting.
`
    : ""
}
This notice is given pursuant to ${NOTICE_LEGAL_BASIS[args.type]} and the bylaws of the Corporation.

${formatDatePH(args.noticeDate ?? new Date())}


____________________________
${args.corp.corporateSecretary ?? "CORPORATE SECRETARY"}
Corporate Secretary`;
}

// ---------------------------------------------------------------------------
// 4) Minutes
// ---------------------------------------------------------------------------
export function minutesTemplate(args: {
  corp: CorpInfo;
  type: MeetingType;
  scheduledAt: Date;
  venue?: string | null;
  agenda?: string | null;
  attendees?: string[];
  resolutions?: { number: string; title: string; body: string }[];
}): string {
  const label = MEETING_TYPE_LABELS[args.type];
  const isStockholders = args.type.includes("STOCKHOLDERS");
  const agendaItems = (args.agenda ?? "")
    .split("\n")
    .map((s) => s.trim())
    .filter(Boolean);

  return `MINUTES OF THE ${label.toUpperCase()}
OF
${args.corp.name.toUpperCase()}

Held on ${formatDateTimePH(args.scheduledAt)}
at ${args.venue ?? "the principal office of the Corporation"}

${isStockholders ? "STOCKHOLDERS PRESENT" : "DIRECTORS PRESENT"}:
${(args.attendees ?? ["[List attendees]"]).map((a) => `• ${a}`).join("\n")}

I. CALL TO ORDER

The meeting was called to order at [time] by [presiding officer], who acted as Chairperson. ${args.corp.corporateSecretary ?? "[Name]"}, Corporate Secretary, recorded the minutes.

II. ${isStockholders ? "CERTIFICATION OF NOTICE AND QUORUM" : "PROOF OF NOTICE AND QUORUM"}

The Corporate Secretary certified that notice of the meeting was duly given to all ${isStockholders ? "stockholders" : "directors"} in accordance with the Revised Corporation Code and the bylaws, and that ${isStockholders ? "stockholders representing a majority of the outstanding capital stock were present or represented" : "a majority of the directors were present"}, constituting a quorum for the transaction of business.

III. MATTERS TAKEN UP
${
  agendaItems.length
    ? agendaItems.map((it, i) => `\n${i + 1}. ${it}\n\n[Discussion and action taken.]`).join("\n")
    : "\n[Summarize the discussion of each agenda item.]"
}

IV. RESOLUTIONS
${
  args.resolutions?.length
    ? args.resolutions
        .map(
          (r) => `
${r.number} — ${r.title}

"RESOLVED, ${r.body}"

The foregoing resolution was approved by the ${isStockholders ? "stockholders" : "Board"}.`
        )
        .join("\n")
    : "\n[Set out each resolution adopted, in full.]"
}

V. ADJOURNMENT

There being no further business, the meeting was adjourned at [time].

CERTIFIED CORRECT:


____________________________
${args.corp.corporateSecretary ?? "CORPORATE SECRETARY"}
Corporate Secretary

ATTESTED:


____________________________
Chairperson of the Meeting`;
}
