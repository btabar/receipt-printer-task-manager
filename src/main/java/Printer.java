import com.github.anastaciocintra.escpos.EscPos;

import java.util.List;

public class Printer {
    public void print (List<Runnable> ticket) {
        for (Runnable command : ticket) {
            command.run();
        }
    }
}
