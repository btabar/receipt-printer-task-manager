import java.io.IOException;

public class Main {
    public static void main(String[] args) throws IOException {
        Validator validator = new Validator();
        PrinterConnector connector = new PrinterConnector();
        TicketBuilder builder = new TicketBuilder(connector.getEscpos());
        builder.buildTicket(args);
        Printer printer = new Printer();
        printer.print(builder);
    }
}
