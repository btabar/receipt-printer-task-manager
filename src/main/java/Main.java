import java.io.IOException;

public class Main {
    public static void main(String[] args) throws IOException {
        Validator validator = new Validator();
        PrinterConnector connector = new PrinterConnector();
        TicketBuilder builder = new TicketBuilder();
        builder.buildTicket(args, connector.getEscpos());
        Printer printer = new Printer();
        printer.print(builder.getCommands());
    }
}
