import picocli.CommandLine.Option;

import java.io.IOException;

// Picocli command — defines CLI options and orchestrates the print workflow when invoked
public class PrinterCli implements Runnable {

    @Option(names = {"-s", "--style"}, description = "Style of the ticket to be printed")
    private String style;

    @Option(names = {"-m", "--message"}, description = "Message to print on ticket")
    private String message;

    @Option(names = {"-d", "--due"}, description = "When the ticket is due")
    private String dueDate;

    // Wires together the connector, builder, and printer to execute a full print job
    @Override
    public void run() {
        try {
            Validator validator = new Validator();
            PrinterConnector connector = new PrinterConnector();
            TicketBuilder builder = new TicketBuilder(connector.getEscpos());
            builder.buildTicket(style, message, dueDate);
            Printer printer = new Printer();
            printer.print(builder);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
}
