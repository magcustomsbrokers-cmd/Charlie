import { PrismaClient } from "@prisma/client";

const prisma = new PrismaClient();

async function main() {
  const existing = await prisma.corporation.findFirst({
    where: { name: "Sampaguita Ventures, Inc." },
  });
  if (existing) {
    console.log("Seed data already present — skipping.");
    return;
  }

  const corp = await prisma.corporation.create({
    data: {
      name: "Sampaguita Ventures, Inc.",
      secRegistrationNo: "CS202501234",
      tin: "010-123-456-000",
      principalOffice: "12F Ayala Tower One, Ayala Avenue, Makati City",
      dateOfIncorporation: new Date("2025-01-15"),
      fiscalYearEnd: "December 31",
      stockClasses: {
        create: { name: "Common", parValue: 1.0, authorizedShares: 10_000_000 },
      },
      officers: {
        create: [
          { name: "Maria Clara Santos", position: "President", isDirector: true },
          { name: "Jose Rizal Cruz", position: "Chairperson", isDirector: true },
          { name: "Andres Bonifacio Reyes", position: "Treasurer", isDirector: true },
          { name: "Gabriela Silang Lopez", position: "Corporate Secretary", isDirector: false },
          { name: "Emilio Aguinaldo Torres", position: "Director", isDirector: true },
        ],
      },
    },
    include: { stockClasses: true },
  });
  const common = corp.stockClasses[0];

  const [maria, jose, andres] = await Promise.all(
    [
      { name: "Maria Clara Santos", nationality: "Filipino", address: "Makati City", email: "maria@example.ph" },
      { name: "Jose Rizal Cruz", nationality: "Filipino", address: "Quezon City", email: "jose@example.ph" },
      { name: "Andres Bonifacio Reyes", nationality: "Filipino", address: "Taguig City", email: "andres@example.ph" },
    ].map((s) => prisma.stockholder.create({ data: { corporationId: corp.id, ...s } }))
  );

  await prisma.subscription.createMany({
    data: [
      { stockholderId: maria.id, stockClassId: common.id, sharesSubscribed: 1_000_000, pricePerShare: 1, amountPaid: 1_000_000 },
      { stockholderId: jose.id, stockClassId: common.id, sharesSubscribed: 750_000, pricePerShare: 1, amountPaid: 750_000 },
      { stockholderId: andres.id, stockClassId: common.id, sharesSubscribed: 750_000, pricePerShare: 1, amountPaid: 500_000 },
    ],
  });

  await prisma.stockCertificate.createMany({
    data: [
      { certificateNo: "001", stockholderId: maria.id, stockClassId: common.id, shares: 1_000_000, dateIssued: new Date("2025-02-01") },
      { certificateNo: "002", stockholderId: jose.id, stockClassId: common.id, shares: 750_000, dateIssued: new Date("2025-02-01") },
    ],
  });
  await prisma.transferBookEntry.createMany({
    data: [
      { corporationId: corp.id, type: "ISSUANCE", toStockholderId: maria.id, certificateNos: "001", shares: 1_000_000, entryDate: new Date("2025-02-01"), notes: "Original issuance" },
      { corporationId: corp.id, type: "ISSUANCE", toStockholderId: jose.id, certificateNos: "002", shares: 750_000, entryDate: new Date("2025-02-01"), notes: "Original issuance" },
    ],
  });

  const pastBoard = await prisma.meeting.create({
    data: {
      corporationId: corp.id,
      type: "REGULAR_BOARD",
      scheduledAt: new Date("2026-03-10T14:00:00+08:00"),
      venue: "Principal office, Makati City",
      agenda: "Approval of 2026 operating budget\nOpening of bank account\nAppointment of external auditor",
      status: "HELD",
      minutes: {
        create: {
          body: "[Minutes of the Regular Board Meeting held 10 March 2026 — see resolutions.]",
          status: "FINAL",
          resolutions: {
            create: [
              {
                number: "BR-2026-001",
                title: "Approval of 2026 Operating Budget",
                body: "that the 2026 operating budget of the Corporation in the total amount of PHP 10,000,000.00 be, as it is hereby, approved.",
              },
              {
                number: "BR-2026-002",
                title: "Opening of Bank Account with BDO",
                body: "that the Corporation be authorized to open a current account with BDO Unibank, Inc., Makati branch, with the President and Treasurer as joint signatories.",
              },
              {
                number: "BR-2026-003",
                title: "Appointment of External Auditor",
                body: "that the accounting firm of Reyes, Tan & Co., CPAs be appointed as external auditor of the Corporation for fiscal year 2026.",
              },
            ],
          },
        },
      },
    },
  });

  const asmDate = new Date();
  asmDate.setDate(asmDate.getDate() + 45);
  asmDate.setHours(10, 0, 0, 0);
  await prisma.meeting.create({
    data: {
      corporationId: corp.id,
      type: "ANNUAL_STOCKHOLDERS",
      scheduledAt: asmDate,
      venue: "Principal office, Makati City (with video conference option)",
      agenda: "",
    },
  });

  await prisma.financialStatement.create({
    data: {
      corporationId: corp.id,
      fiscalYear: 2025,
      periodEnd: new Date("2025-12-31"),
      type: "AUDITED",
      totalAssets: 12_500_000,
      totalLiabilities: 3_200_000,
      totalEquity: 9_300_000,
      revenue: 8_400_000,
      netIncome: 1_150_000,
      filedWithSec: false,
      notes: "AFS audited by Reyes, Tan & Co., CPAs — pending SEC filing.",
    },
  });

  console.log(`Seeded demo corporation "${corp.name}" (${corp.id}), incl. past board meeting ${pastBoard.id} with 3 resolutions.`);
}

main()
  .catch((e) => {
    console.error(e);
    process.exit(1);
  })
  .finally(() => prisma.$disconnect());
