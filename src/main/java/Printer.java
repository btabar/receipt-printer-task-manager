import com.github.anastaciocintra.escpos.EscPos;
import com.github.anastaciocintra.escpos.EscPosConst;
import com.github.anastaciocintra.escpos.Style;

import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class Printer {
    // Executes all queued commands in the given TicketBuilder
    public void print (TicketBuilder ticket) throws IOException{
        ticket.execute();
    }

    // Prints a right-aligned timestamp and cuts the paper — used for testing the printer connection
    public void testPrint(EscPos escpos) throws IOException {
        LocalDateTime currentTime = LocalDateTime.now();
        DateTimeFormatter formatedTime = DateTimeFormatter.ofPattern("MM-dd-yyyy hh:mm:ss a");
        String stringTime = currentTime.format(formatedTime);
        Style rightAlign = new Style().setJustification((EscPosConst.Justification.Right));
        escpos.setStyle((rightAlign));
        escpos.writeLF(stringTime);
        escpos.feed(4);
        escpos.cut(EscPos.CutMode.FULL);
        escpos.close();
    }
}
