import { Printer as EscposPrinter } from "escpos";
import { TicketBuilder, formatTimestamp } from "./ticketBuilder";

export class Printer {
  print(ticket: TicketBuilder): void {
    ticket.execute();
  }

  testPrint(escpos: EscposPrinter): void {
    const stringTime = formatTimestamp(new Date());
    escpos.align("RT");
    escpos.println(stringTime);
    escpos.cut(false, 4);
    escpos.close();
  }
}
