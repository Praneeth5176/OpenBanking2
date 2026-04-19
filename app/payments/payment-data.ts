export type PaymentStatus =
  | "CREATED"
  | "INITIATED"
  | "PROCESSING"
  | "SUCCESS"
  | "FAILED"
  | "CANCELLED";

export type PaymentHistoryEntry = {
  status: PaymentStatus;
  at: string;
  detail: string;
};

export type PaymentRecord = {
  id: string;
  debtorAccountId: string;
  creditorAccountNumber: string;
  creditorName: string;
  amount: number;
  currency: string;
  status: PaymentStatus;
  initiatedAt: string;
  remarks: string;
  tenant: string;
  rail: string;
  history: PaymentHistoryEntry[];
};

export const paymentRecords: PaymentRecord[] = [
  {
    id: "PMT-90214",
    debtorAccountId: "ACC-24018",
    creditorAccountNumber: "DE89 3704 0044 0532 0199 10",
    creditorName: "Novus Payroll Services",
    amount: 18420,
    currency: "EUR",
    status: "SUCCESS",
    initiatedAt: "2026-04-18 10:42",
    remarks: "Monthly payroll batch",
    tenant: "Atlas Treasury",
    rail: "SEPA",
    history: [
      {
        status: "CREATED",
        at: "2026-04-18 10:39",
        detail: "Payment draft created by ops.platform"
      },
      {
        status: "INITIATED",
        at: "2026-04-18 10:40",
        detail: "Debtor account validation completed"
      },
      {
        status: "PROCESSING",
        at: "2026-04-18 10:41",
        detail: "Submitted to SEPA settlement rail"
      },
      {
        status: "SUCCESS",
        at: "2026-04-18 10:42",
        detail: "Settlement confirmation received"
      }
    ]
  },
  {
    id: "PMT-90208",
    debtorAccountId: "ACC-24011",
    creditorAccountNumber: "GB82 WEST 1234 5698 7654 10",
    creditorName: "Northern Insurance",
    amount: 3280,
    currency: "GBP",
    status: "PROCESSING",
    initiatedAt: "2026-04-18 10:31",
    remarks: "Policy renewal transfer",
    tenant: "Northwind Bank",
    rail: "FPS",
    history: [
      {
        status: "CREATED",
        at: "2026-04-18 10:28",
        detail: "Payment requested by partner portal"
      },
      {
        status: "INITIATED",
        at: "2026-04-18 10:29",
        detail: "Risk checks passed"
      },
      {
        status: "PROCESSING",
        at: "2026-04-18 10:31",
        detail: "Awaiting beneficiary bank confirmation"
      }
    ]
  },
  {
    id: "PMT-90195",
    debtorAccountId: "ACC-23992",
    creditorAccountNumber: "US00 0012 0099 8300",
    creditorName: "Harbor Infrastructure LLC",
    amount: 27910,
    currency: "USD",
    status: "FAILED",
    initiatedAt: "2026-04-18 10:14",
    remarks: "Vendor invoice 2048",
    tenant: "Harbor Credit",
    rail: "ACH",
    history: [
      {
        status: "CREATED",
        at: "2026-04-18 10:08",
        detail: "Payment draft created"
      },
      {
        status: "INITIATED",
        at: "2026-04-18 10:10",
        detail: "Compliance screening completed"
      },
      {
        status: "PROCESSING",
        at: "2026-04-18 10:12",
        detail: "Submitted to ACH processor"
      },
      {
        status: "FAILED",
        at: "2026-04-18 10:14",
        detail: "Beneficiary account verification failed"
      }
    ]
  },
  {
    id: "PMT-90191",
    debtorAccountId: "ACC-23974",
    creditorAccountNumber: "FR14 2004 1010 0505 0001 3M02 400",
    creditorName: "Cedar Travel GmbH",
    amount: 920,
    currency: "EUR",
    status: "INITIATED",
    initiatedAt: "2026-04-18 10:02",
    remarks: "Travel reimbursement",
    tenant: "Cedar Finance",
    rail: "SEPA Instant",
    history: [
      {
        status: "CREATED",
        at: "2026-04-18 10:00",
        detail: "Payment initiated from finance app"
      },
      {
        status: "INITIATED",
        at: "2026-04-18 10:02",
        detail: "Customer authentication captured"
      }
    ]
  },
  {
    id: "PMT-90174",
    debtorAccountId: "ACC-23948",
    creditorAccountNumber: "AU00 7788 6604 1020",
    creditorName: "Pacific Settlements",
    amount: 7130,
    currency: "AUD",
    status: "CANCELLED",
    initiatedAt: "2026-04-18 09:46",
    remarks: "Settlement window missed",
    tenant: "Lighthouse Wealth",
    rail: "NPP",
    history: [
      {
        status: "CREATED",
        at: "2026-04-18 09:41",
        detail: "Payment draft created"
      },
      {
        status: "INITIATED",
        at: "2026-04-18 09:43",
        detail: "Submitted for approval"
      },
      {
        status: "CANCELLED",
        at: "2026-04-18 09:46",
        detail: "Cancelled by operator before settlement"
      }
    ]
  },
  {
    id: "PMT-90165",
    debtorAccountId: "ACC-24018",
    creditorAccountNumber: "DE12 3004 0044 0532 0111 19",
    creditorName: "Lighthouse Vendor Group",
    amount: 12600,
    currency: "EUR",
    status: "CREATED",
    initiatedAt: "2026-04-18 09:33",
    remarks: "Pending treasury approval",
    tenant: "Atlas Treasury",
    rail: "SEPA",
    history: [
      {
        status: "CREATED",
        at: "2026-04-18 09:33",
        detail: "Draft created and awaiting approval"
      }
    ]
  }
];

export function getPaymentById(paymentId: string) {
  return paymentRecords.find((payment) => payment.id === paymentId) ?? null;
}

const STORAGE_KEY = "open-banking-payments";

export function loadStoredPayments() {
  if (typeof window === "undefined") {
    return paymentRecords;
  }

  const rawValue = window.localStorage.getItem(STORAGE_KEY);
  if (!rawValue) {
    return paymentRecords;
  }

  try {
    const parsed = JSON.parse(rawValue) as PaymentRecord[];
    return Array.isArray(parsed) && parsed.length > 0 ? parsed : paymentRecords;
  } catch {
    return paymentRecords;
  }
}

export function saveStoredPayments(payments: PaymentRecord[]) {
  if (typeof window === "undefined") {
    return;
  }

  window.localStorage.setItem(STORAGE_KEY, JSON.stringify(payments));
}

export function getStoredPaymentById(paymentId: string) {
  return loadStoredPayments().find((payment) => payment.id === paymentId) ?? null;
}
