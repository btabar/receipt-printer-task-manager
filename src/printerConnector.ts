import { Printer as EscposPrinter } from "escpos";
import { WindowsRawPrinterAdapter } from "./printerAdapter";
import { PRINTER_NAME } from "./config";

export class PrinterConnector {
  private readonly escpos: EscposPrinter;

  constructor() {
    const adapter = new WindowsRawPrinterAdapter(PRINTER_NAME);
    adapter.open();
    this.escpos = new EscposPrinter(adapter);
  }

  getEscpos(): EscposPrinter {
    return this.escpos;
  }
}
