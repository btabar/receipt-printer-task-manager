import { Printer as EscposPrinter } from "escpos";
import wrap from "word-wrap";
import type { PrintCommand } from "./printCommand";

type StyleFlagType = "URGENCY" | "DIFFICULTY";

// Lower order applies first (matches Java StyleFlag enum ordinal order).
const STYLE_FLAG_ORDER: Record<StyleFlagType, number> = {
  URGENCY: 0,
  DIFFICULTY: 1,
};

const URGENCY_LEVELS: Record<string, string> = {
  u: "URGENT",
  h: "HIGH",
  n: "NORMAL",
  l: "LOW",
};

const DIFFICULTY_LEVELS: Record<string, string> = {
  c: "COMPLEX",
  d: "DIFFICULT",
  s: "STANDARD",
  e: "EASY",
  k: "UNKNOWN",
};

function styleFlagForCode(code: string): StyleFlagType {
  if (code in URGENCY_LEVELS) return "URGENCY";
  if (code in DIFFICULTY_LEVELS) return "DIFFICULTY";
  throw new Error(`Unknown code: ${code}`);
}

function resetStyle(escpos: EscposPrinter): void {
  escpos.size(0, 0);
  escpos.setReverseColors(false);
}

function applyStyleFlag(
  flag: StyleFlagType,
  code: string,
  escpos: EscposPrinter,
  commands: PrintCommand[],
): void {
  if (flag === "URGENCY") {
    const level = URGENCY_LEVELS[code];
    commands.push(() => {
      escpos.setReverseColors(true);
      escpos.size(2, 2);
    });
    commands.push(() => escpos.println(level));
    commands.push(() => escpos.feed(2));
  } else {
    const level = DIFFICULTY_LEVELS[code];
    commands.push(() => resetStyle(escpos));
    commands.push(() => escpos.println(level));
    commands.push(() => escpos.feed(2));
  }
}

export function formatTimestamp(date: Date): string {
  const pad = (n: number) => n.toString().padStart(2, "0");
  const month = pad(date.getMonth() + 1);
  const day = pad(date.getDate());
  const year = date.getFullYear();
  const hours24 = date.getHours();
  const period = hours24 >= 12 ? "PM" : "AM";
  const hours12 = hours24 % 12 === 0 ? 12 : hours24 % 12;
  const minutes = pad(date.getMinutes());
  const seconds = pad(date.getSeconds());
  return `${month}-${day}-${year} ${pad(hours12)}:${minutes}:${seconds} ${period}`;
}

export class TicketBuilder {
  private commands: PrintCommand[] = [];
  private readonly escpos: EscposPrinter;

  constructor(escpos: EscposPrinter) {
    this.escpos = escpos;
  }

  getCommands(): PrintCommand[] {
    return this.commands;
  }

  buildTicket(style: string, message: string, dueDate: string): void {
    const escpos = this.escpos;
    this.commands = [];
    this.commands.push(() => escpos.feed(5));

    const codeArray = style.split("");
    const flagEntries = codeArray.map((code) => ({
      flag: styleFlagForCode(code),
      code,
    }));

    flagEntries.sort(
      (a, b) => STYLE_FLAG_ORDER[a.flag] - STYLE_FLAG_ORDER[b.flag],
    );

    for (const { flag, code } of flagEntries) {
      applyStyleFlag(flag, code, escpos, this.commands);
      this.commands.push(() => resetStyle(escpos));
    }

    this.commands.push(() =>
      escpos.println(wrap(message, { width: 48, indent: "", newline: "\n" })),
    );
    this.commands.push(() => escpos.feed(5));
    this.addTimestamp();
    this.commands.push(() => escpos.close());
  }

  private addTimestamp(): void {
    const escpos = this.escpos;
    const stringTime = formatTimestamp(new Date());
    this.commands.push(() => escpos.align("RT"));
    this.commands.push(() => escpos.println(stringTime));
    this.commands.push(() => escpos.cut(false, 4));
  }

  execute(): void {
    for (const command of this.commands) {
      command();
    }
  }
}
