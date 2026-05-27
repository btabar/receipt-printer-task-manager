import com.github.anastaciocintra.escpos.EscPos;
import com.github.anastaciocintra.output.PrinterOutputStream;

import javax.print.PrintService;
import java.io.IOException;


public class PrinterConnector {

    private final EscPos escpos;

    // Locates the printer by name and opens an EscPos stream to it
    public PrinterConnector () throws IOException {
        PrintService printService = PrinterOutputStream.getPrintServiceByName(Config.PRINTER_NAME);
        PrinterOutputStream printerOutputStream = new PrinterOutputStream(printService);
        this.escpos = new EscPos(printerOutputStream);
    }

    // Returns the EscPos instance for sending commands to the printer
    public EscPos getEscpos() {
        return escpos;
    }
}
