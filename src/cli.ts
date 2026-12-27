import { Command } from "commander";
import { Validator } from "./validator";
import { PrinterConnector } from "./printerConnector";
import { TicketBuilder } from "./ticketBuilder";
import { Printer } from "./printer";

interface CliOptions {
  style: string;
  message: string;
  due?: string;
}

export function createCli(): Command {
  const program = new Command();

  program
    .option("-s, --style <style>", "Style of the ticket to be printed")
    .option("-m, --message <message>", "Message to print on ticket")
    .option("-d, --due <dueDate>", "When the ticket is due")
    .action((options: CliOptions) => {
      new Validator();
      const connector = new PrinterConnector();
      const builder = new TicketBuilder(connector.getEscpos());
      builder.buildTicket(options.style, options.message, options.due ?? "");
      const printer = new Printer();
      printer.print(builder);
    });

  return program;
}
