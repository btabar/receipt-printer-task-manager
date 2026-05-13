import com.github.anastaciocintra.escpos.EscPos;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class TicketBuilder {
    private List<Runnable> commands;

    public List<Runnable> getCommands() {
        return commands;
    }

    public void buildTicket (String[] args, EscPos escpos) throws IOException {
        this.commands = new ArrayList<>();
        this.commands.add(() -> {
            try {
                escpos.writeLF("Hell yeah!");
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
        this.commands.add(() -> {
            try {
                escpos.feed(5).cut(EscPos.CutMode.FULL);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
        this.commands.add(() -> {
            try {
                escpos.close();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
    }
}
